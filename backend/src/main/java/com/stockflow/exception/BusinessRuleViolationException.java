package com.stockflow.exception;

/**
 * Exception thrown when a request conflicts with a StockFlow business rule.
 */
public class BusinessRuleViolationException extends RuntimeException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
