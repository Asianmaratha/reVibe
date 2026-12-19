package com.revibe.exception;

/** 404 - the thing the client asked for does not exist (or is hidden from them). */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
