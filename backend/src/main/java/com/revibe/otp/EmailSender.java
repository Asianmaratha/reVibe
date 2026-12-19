package com.revibe.otp;

/** Sends one plain-text email. The real implementation uses SMTP; see application-local.properties.example. */
public interface EmailSender {

    void send(String to, String subject, String body);
}
