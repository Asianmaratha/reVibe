package com.revibe.exception;

/** 409 - the request is valid but clashes with the current state (duplicate email, already sold, ...). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
