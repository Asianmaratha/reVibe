package com.revibe.otp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * DEVELOPMENT ONLY. Nothing is really sent: the SMS text (with the code) is printed in the backend terminal.
 * Switch to real SMS with app.sms.provider=twilio. This class refuses to start in production.
 */
@Component
@ConditionalOnProperty(name = "app.sms.provider", havingValue = "console", matchIfMissing = true)
public class ConsoleSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(ConsoleSmsSender.class);

    public ConsoleSmsSender(Environment env) {
        if (env.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException(
                    "app.sms.provider=console is not allowed in production. Set SMS_PROVIDER=twilio and the Twilio settings.");
        }
        log.warn("SMS OTP IS IN DEV MODE: SMS are NOT sent, the code is printed here. "
                + "Set app.sms.provider=twilio in application-local.properties to send real SMS.");
    }

    @Override
    public void send(String toNumber, String message) {
        log.warn("[DEV ONLY - SMS NOT sent] To: {} | {}", toNumber, message);
    }
}
