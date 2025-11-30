package com.assessment.order.dto;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import java.util.List;

public class BulkStatusUpdateRequest {

    @NotNull(message = "Order IDs cannot be null")
    @NotEmpty(message = "Order IDs list cannot be empty")
    private List<Long> orderIds;

    @NotNull(message = "New status cannot be null")
    @Pattern(
            regexp = "PENDING|PROCESSING|SHIPPED|DELIVERED|CANCELLED",
            message = "Status must be one of: PENDING, PROCESSING, SHIPPED, DELIVERED, CANCELLED"
    )
    private String newStatus;

    public BulkStatusUpdateRequest() {}

    public BulkStatusUpdateRequest(List<Long> orderIds, String newStatus) {
        this.orderIds = orderIds;
        this.newStatus = newStatus;
    }

    public List<Long> getOrderIds() {
        return orderIds;
    }

    public void setOrderIds(List<Long> orderIds) {
        this.orderIds = orderIds;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }
}
