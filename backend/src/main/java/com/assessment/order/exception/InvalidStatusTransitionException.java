package com.assessment.order.exception;

public class InvalidStatusTransitionException extends RuntimeException {

    private Long orderId;
    private String currentStatus;
    private String requestedStatus;

    public InvalidStatusTransitionException(Long orderId, String currentStatus, String requestedStatus) {
        super(String.format(
            "Invalid status transition for order %d: cannot change from '%s' to '%s'",
            orderId, currentStatus, requestedStatus
        ));
        this.orderId = orderId;
        this.currentStatus = currentStatus;
        this.requestedStatus = requestedStatus;
    }

    public InvalidStatusTransitionException(String message) {
        super(message);
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getCurrentStatus() {
        return currentStatus;
    }

    public String getRequestedStatus() {
        return requestedStatus;
    }
}


