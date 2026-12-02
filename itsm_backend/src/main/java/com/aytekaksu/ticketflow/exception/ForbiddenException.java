package com.aytekaksu.ticketflow.exception;

public class ForbiddenException extends BaseException {
    public ForbiddenException(String message) {
        super(message, ErrorCode.FORBIDDEN);
    }

    public ForbiddenException() {
        this(ErrorCode.FORBIDDEN.getDefaultMessage());
    }
}
