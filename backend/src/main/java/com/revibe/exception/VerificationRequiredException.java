package com.revibe.exception;

/** 403 - the password was right but the email or phone is not verified yet. */
public class VerificationRequiredException extends RuntimeException {
    public VerificationRequiredException(String message) {
        super(message);
    }
}
