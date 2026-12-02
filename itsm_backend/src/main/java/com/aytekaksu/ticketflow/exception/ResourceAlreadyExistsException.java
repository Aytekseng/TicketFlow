package com.aytekaksu.ticketflow.exception;

public class ResourceAlreadyExistsException extends BaseException {
    public ResourceAlreadyExistsException(String message) {
        super(message,ErrorCode.RESOURCE_ALREADY_EXISTS);
    }
}
