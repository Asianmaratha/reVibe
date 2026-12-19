package com.revibe.exception;

/** 503 - an outside service (email or SMS provider) did not accept the message. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
