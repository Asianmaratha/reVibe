package com.revibe.exception;

/** 400 - the request itself is wrong (business-rule validation that annotations cannot express). */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
