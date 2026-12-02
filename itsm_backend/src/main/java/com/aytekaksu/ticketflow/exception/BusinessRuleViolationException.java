package com.aytekaksu.ticketflow.exception;

public class BusinessRuleViolationException extends BaseException {
    public BusinessRuleViolationException(String message) {
        super(message,ErrorCode.BUSINESS_RULE_VIOLATION);
    }
}
