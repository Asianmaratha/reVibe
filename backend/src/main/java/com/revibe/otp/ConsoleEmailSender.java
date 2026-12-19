package com.revibe.otp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * DEVELOPMENT ONLY. Nothing is really sent: the email text (with the code) is printed in the backend terminal.
 * Switch to real emails with app.mail.provider=smtp. This class refuses to start in production.
 */
@Component
@ConditionalOnProperty(name = "app.mail.provider", havingValue = "console", matchIfMissing = true)
public class ConsoleEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(ConsoleEmailSender.class);

    public ConsoleEmailSender(Environment env) {
        if (env.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException(
                    "app.mail.provider=console is not allowed in production. Set MAIL_PROVIDER=smtp and the spring.mail.* settings.");
        }
        log.warn("EMAIL OTP IS IN DEV MODE: emails are NOT sent, the code is printed here. "
                + "Set app.mail.provider=smtp in application-local.properties to send real emails.");
    }

    @Override
    public void send(String to, String subject, String body) {
        log.warn("[DEV ONLY - email NOT sent] To: {} | Subject: {} | {}", to, subject, body.replace('\n', ' '));
    }
}
