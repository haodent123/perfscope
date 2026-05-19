package com.perfscope.server.alert.notifier;

import com.perfscope.server.alert.model.ChannelConfig;
import com.perfscope.server.entity.AlertEvent;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBean(JavaMailSender.class)
public class EmailNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);

    private final JavaMailSender mailSender;

    public EmailNotifier(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public String getType() {
        return "email";
    }

    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        if (config == null || config.getEmails() == null || config.getEmails().isEmpty()) {
            log.warn("[EmailNotifier] No recipients configured");
            return false;
        }
        try {
            String title = String.format("[Perfscope Alert] %s | %s", alert.getRuleName(), alert.getSeverity());
            String content = buildContent(alert);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(config.getFrom() != null ? config.getFrom() : "perfscope@company.com");
            helper.setTo(config.getEmails().toArray(new String[0]));
            helper.setSubject(title);
            helper.setText(content, true);
            mailSender.send(message);
            log.info("[EmailNotifier] Sent alert to {}", config.getEmails());
            return true;
        } catch (Exception e) {
            log.error("[EmailNotifier] Failed to send email", e);
            return false;
        }
    }

    private String buildContent(AlertEvent alert) {
        return String.format("""
                <h3>%s</h3>
                <p><b>Project:</b> %s</p>
                <p><b>Interface:</b> %s</p>
                <p><b>Duration:</b> %dms (threshold: %dms)</p>
                <p><b>Status:</b> %s</p>
                <p><b>Trace ID:</b> %s</p>
                """,
                alert.getRuleName(), alert.getProjectId(), alert.getInterfacePath(),
                alert.getDurationMs(), alert.getThresholdMs(),
                alert.getStatus(), alert.getSampleTraceId());
    }
}
