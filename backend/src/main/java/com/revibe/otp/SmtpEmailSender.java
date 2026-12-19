package com.revibe.otp;

import com.revibe.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Sends real emails through any SMTP server (Gmail, Brevo, SES, ...). Configure spring.mail.* in application-local.properties. */
@Component
@ConditionalOnProperty(name = "app.mail.provider", havingValue = "smtp")
public class SmtpEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(SmtpEmailSender.class);

    private final JavaMailSender mailSender;
    private final String from;

    public SmtpEmailSender(ObjectProvider<JavaMailSender> mailSenderProvider,
                           @Value("${app.mail.from:}") String configuredFrom,
                           @Value("${spring.mail.username:}") String smtpUsername) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        if (this.mailSender == null) {
            throw new IllegalStateException("app.mail.provider=smtp but spring.mail.host is not set. "
                    + "Add the spring.mail.* settings to application-local.properties.");
        }
        this.from = configuredFrom.isBlank() ? smtpUsername : configuredFrom;
        if (this.from.isBlank()) {
            throw new IllegalStateException("Set app.mail.from or spring.mail.username so emails have a sender address.");
        }
    }

    @Override
    public void send(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            // the technical reason goes to the server log only (it never contains the password)
            log.error("Could not send email to {}: {}", Masking.email(to), ex.getMessage());
            throw new ServiceUnavailableException("We could not send the email right now. Please try again in a minute.");
        }
    }
}
