package com.revibe.otp;

/** Sends one SMS to a number in international format, for example +919876543210. */
public interface SmsSender {

    void send(String toNumber, String message);
}
