package com.revibe.exception;

/** 403 - the user is logged in but is not allowed to do this. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
