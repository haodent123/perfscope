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

        String[] targetArray = targets.toArray(new String[0]);

        AgentBuilder builder = new AgentBuilder.Default()
            .with(AgentBuilder.Listener.StreamWriting.toSystemOut().withErrorsOnly())
            .ignore(ElementMatchers.nameStartsWith("net.bytebuddy."));

        // Intercept Filter.doFilter (public)
        builder.type(ElementMatchers.namedOneOf("jakarta.servlet.Filter", "javax.servlet.Filter"))
            .transform((b, td, cl, m, pd) ->
                b.method(ElementMatchers.named("doFilter").and(ElementMatchers.isPublic()))
                 .intercept(Advice.to(PerfInterceptor.class))
            );

        // Intercept DispatcherServlet.service / doDispatch (protected is OK for Advice)
        builder.type(ElementMatchers.named("org.springframework.web.servlet.DispatcherServlet"))
            .transform((b, td, cl, m, pd) ->
                b.method(ElementMatchers.namedOneOf("service", "doDispatch"))
                 .intercept(Advice.to(PerfInterceptor.class))
            );

        // Intercept DispatcherHandler.handle (WebFlux)
        builder.type(ElementMatchers.named("org.springframework.web.reactive.DispatcherHandler"))
            .transform((b, td, cl, m, pd) ->
                b.method(ElementMatchers.named("handle"))
                 .intercept(Advice.to(PerfInterceptor.class))
            );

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

        builder.installOn(inst);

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
