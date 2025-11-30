package com.assessment.order.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Response DTO for bulk status update operation
 */
public class BulkStatusUpdateResponse {

    private List<Long> successful;
    private List<FailedOrderUpdate> failed;

    public BulkStatusUpdateResponse() {
        this.successful = new ArrayList<>();
        this.failed = new ArrayList<>();
    }

    public BulkStatusUpdateResponse(List<Long> successful, List<FailedOrderUpdate> failed) {
        this.successful = successful;
        this.failed = failed;
    }

    public List<Long> getSuccessful() {
        return successful;
    }

    public void setSuccessful(List<Long> successful) {
        this.successful = successful;
    }

    public List<FailedOrderUpdate> getFailed() {
        return failed;
    }

    public void setFailed(List<FailedOrderUpdate> failed) {
        this.failed = failed;
    }

    public void addSuccessful(Long orderId) {
        this.successful.add(orderId);
    }

    public void addFailed(Long orderId, String reason) {
        this.failed.add(new FailedOrderUpdate(orderId, reason));
    }

    public static class FailedOrderUpdate {
        private Long orderId;
        private String reason;

        public FailedOrderUpdate() {}

        public FailedOrderUpdate(Long orderId, String reason) {
            this.orderId = orderId;
            this.reason = reason;
        }

        public Long getOrderId() {
            return orderId;
        }

        public void setOrderId(Long orderId) {
            this.orderId = orderId;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}

