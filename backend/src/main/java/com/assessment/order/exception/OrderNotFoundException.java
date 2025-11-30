package com.assessment.order.exception;

public class OrderNotFoundException extends RuntimeException {

    private Long orderId;

    public OrderNotFoundException(Long orderId) {
        super("Order not found with id: " + orderId);
        this.orderId = orderId;
    }

    public OrderNotFoundException(String message) {
        super(message);
    }

    public Long getOrderId() {
        return orderId;
    }
}

