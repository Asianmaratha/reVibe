package com.revibe.exception;

/** 429 - too many codes or requests in a short time. */
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
