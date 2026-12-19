package com.revibe;

import com.revibe.otp.EmailSender;
import com.revibe.otp.SmsSender;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Test-only replacement for the email and SMS senders. It "delivers" nothing and remembers the last 6-digit code per
 * recipient, so the tests can act like a user who reads the email or SMS.
 */
@Component
@Primary
@Profile("test")
public class OtpCapture implements EmailSender, SmsSender {

    private static final Pattern CODE = Pattern.compile("\\b(\\d{6})\\b");

    private final Map<String, String> lastCodes = new ConcurrentHashMap<>();

    @Override
    public void send(String to, String subject, String body) {
        remember(to, body);
    }

    @Override
    public void send(String toNumber, String message) {
        remember(toNumber, message);
    }

    /** The newest code sent to this email address or phone number (+91...). */
    public String codeFor(String recipient) {
        String code = lastCodes.get(recipient);
        if (code == null) {
            throw new IllegalStateException("No code was sent to " + recipient);
        }
        return code;
    }

    private void remember(String recipient, String text) {
        Matcher m = CODE.matcher(text);
        if (!m.find()) {
            throw new IllegalStateException("The message has no 6-digit code: " + text);
        }
        lastCodes.put(recipient, m.group(1));
    }
}
