package com.perfscope.agent;

import com.perfscope.agent.buffer.EventBuffer;
import com.perfscope.agent.config.ConfigUpdater;
import com.perfscope.agent.interceptor.PerfInterceptor;
import com.perfscope.agent.monitor.SelfProtectionMonitor;
import com.perfscope.agent.sender.EventSender;
import com.perfscope.agent.sender.FileEventSender;
import com.perfscope.agent.sender.KafkaEventSender;
import com.perfscope.common.model.AgentConfig;
import net.bytebuddy.agent.builder.AgentBuilder;
import net.bytebuddy.asm.Advice;
import net.bytebuddy.matcher.ElementMatchers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.instrument.Instrumentation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PerfAgent {

    private static final Logger log = LoggerFactory.getLogger(PerfAgent.class);

    public static void premain(String agentArgs, Instrumentation inst) {
        try {
            doPremain(agentArgs, inst);
        } catch (Throwable t) {
            System.err.println("[Perfscope] FATAL: Agent failed to start, continuing without agent. " + t);
            t.printStackTrace();
        }
    }

    private static void doPremain(String agentArgs, Instrumentation inst) {
        log.info("[Perfscope] Agent starting... args={}", agentArgs);

        AgentConfig config = AgentConfig.fromArgs(agentArgs);

        EventBuffer buffer = new EventBuffer(config);
        EventSender sender = createSender(config, buffer);
        log.debug("[PerfAgent] sender type: {}, classloader: {}", sender.getClass().getName(), sender.getClass().getClassLoader());
        sender.start();

        PerfInterceptor.init(config, buffer);
        log.debug("[PerfAgent] PerfInterceptor classloader: {}", PerfInterceptor.class.getClassLoader());

        List<String> targets = new ArrayList<>(Arrays.asList(
            "jakarta.servlet.Filter",
            "javax.servlet.Filter",
            "org.springframework.web.servlet.DispatcherServlet",
            "org.springframework.web.reactive.DispatcherHandler"
        ));
        if (config.getInterceptClasses() != null && !config.getInterceptClasses().isEmpty()) {
            for (String cls : config.getInterceptClasses().split(",")) {
                String trimmed = cls.trim();
                if (!trimmed.isEmpty()) {
                    try {
                        Class.forName(trimmed, false, PerfAgent.class.getClassLoader());
                        targets.add(trimmed);
                    } catch (ClassNotFoundException e) {
                        log.warn("[PerfAgent] Intercept class not found: {}", trimmed);
                    }
                }
            }
        }

        // Delayed retransform: ParallelWebappClassLoader loads classes without notifying transformer;
        // we scan loaded classes every 5s and retransform matching ones.
        final java.util.Set<String> delayTransformed = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
        Thread delayThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(5000);
                    for (Class<?> clazz : inst.getAllLoadedClasses()) {
                        String name = clazz.getName();
                        if ((name.contains("DispatcherServlet") || name.contains("Filter")) && delayTransformed.add(name)) {
                            try {
                                inst.retransformClasses(clazz);
                                System.err.println("[Perfscope] Retransform success: " + name);
                            } catch (Exception e) {
                                System.err.println("[Perfscope] Retransform failed: " + name + " - " + e.getMessage());
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    break;
                }
            }
        }, "perfscope-delay-transform");
        delayThread.setDaemon(true);
        delayThread.start();

        AgentBuilder builder = new AgentBuilder.Default()
            .with(AgentBuilder.RedefinitionStrategy.RETRANSFORMATION)
            .with(new AgentBuilder.Listener() {
                @Override
                public void onDiscovery(String typeName, ClassLoader classLoader, net.bytebuddy.utility.JavaModule module, boolean loaded) {
                    if (typeName.contains("DispatcherServlet")) {
                        System.err.println("[Perfscope] DISCOVERY: " + typeName + " loaded=" + loaded);
                    }
                }
                @Override
                public void onTransformation(net.bytebuddy.description.type.TypeDescription typeDescription, ClassLoader classLoader, net.bytebuddy.utility.JavaModule module, boolean loaded, net.bytebuddy.dynamic.DynamicType dynamicType) {
                    System.err.println("[Perfscope] TRANSFORMED: " + typeDescription.getName());
                }
                @Override
                public void onIgnored(net.bytebuddy.description.type.TypeDescription typeDescription, ClassLoader classLoader, net.bytebuddy.utility.JavaModule module, boolean loaded) {
                    if (typeDescription.getName().contains("DispatcherServlet")) {
                        System.err.println("[Perfscope] IGNORED: " + typeDescription.getName());
                    }
                }
                @Override
                public void onError(String typeName, ClassLoader classLoader, net.bytebuddy.utility.JavaModule module, boolean loaded, Throwable throwable) {
                    System.err.println("[Perfscope] TRANSFORM ERROR: " + typeName + " - " + throwable);
                }
                @Override
                public void onComplete(String typeName, ClassLoader classLoader, net.bytebuddy.utility.JavaModule module, boolean loaded) {
                    if (typeName.contains("DispatcherServlet")) {
                        System.err.println("[Perfscope] COMPLETE: " + typeName + " loaded=" + loaded);
                    }
                }
            })
            .ignore(ElementMatchers.nameStartsWith("net.bytebuddy."));

        // Intercept Filter.doFilter - only instrument classes that declare doFilter themselves
        builder.type(ElementMatchers.nameMatches(".*[Ff]ilter.*"))
            .transform((b, td, cl, m, pd) ->
                b.method(ElementMatchers.named("doFilter").and(ElementMatchers.isPublic()))
                 .intercept(Advice.to(PerfInterceptor.class))
            );

        // Intercept DispatcherServlet - test with any method first
        builder.type(ElementMatchers.named("org.springframework.web.servlet.DispatcherServlet"))
            .transform((b, td, cl, m, pd) -> {
                System.err.println("[Perfscope] TRANSFORM lambda called for: " + td.getName() + ", methods=" + td.getDeclaredMethods().size());
                return b.method(ElementMatchers.any())
                 .intercept(Advice.to(PerfInterceptor.class));
            });

        // Intercept any user-specified classes
        for (String cls : targets) {
            if (!cls.startsWith("org.springframework") && !cls.contains("servlet")) {
                builder.type(ElementMatchers.named(cls))
                    .transform((b, td, cl, m, pd) ->
                        b.method(ElementMatchers.namedOneOf("doFilter", "service", "handle", "handleRequest"))
                         .intercept(Advice.to(PerfInterceptor.class))
                    );
            }
        }

        try {
            builder.installOn(inst);
            log.info("[Perfscope] ByteBuddy instrument installed successfully");
        } catch (Exception e) {
            log.error("[Perfscope] ByteBuddy install failed, agent will not intercept requests", e);
        }

        // Start config updater (SSE / polling)
        ConfigUpdater configUpdater = new ConfigUpdater(config);
        configUpdater.start();

        // Start self-protection monitor
        SelfProtectionMonitor monitor = new SelfProtectionMonitor(config);
        monitor.start();

        log.info("[Perfscope] Agent installed. Project={}", config.getProjectId());

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("[Perfscope] Agent shutting down...");
            sender.shutdown();
            configUpdater.shutdown();
            monitor.shutdown();
        }));
    }

    private static EventSender createSender(AgentConfig config, EventBuffer buffer) {
        String transport = config.getTransportType();
        if ("kafka".equalsIgnoreCase(transport)) {
            return new KafkaEventSender(config, buffer);
        } else if ("file".equalsIgnoreCase(transport)) {
            return new FileEventSender(config, buffer);
        } else if ("memory".equalsIgnoreCase(transport)) {
            return new FileEventSender(config, buffer, true);
        } else {
            return new KafkaEventSender(config, buffer);
        }
    }
}
