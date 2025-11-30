import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.assessment.order.dto.BulkStatusUpdateRequest;
import com.assessment.order.dto.BulkStatusUpdateResponse;

import java.util.Arrays;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class BulkStatusUpdateEndpointTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Test: Successful bulk update - all orders updated successfully
     */
    @Test
    public void testBulkUpdateSuccessful() throws Exception {
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(1L, 2L, 3L),
            "PROCESSING"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successful", hasSize(3)))
                .andExpect(jsonPath("$.successful", hasItems(1, 2, 3)))
                .andExpect(jsonPath("$.failed", hasSize(0)));
    }

    /**
     * Test: Invalid status - should return HTTP 400
     */
    @Test
    public void testInvalidStatus() throws Exception {
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(1L),
            "INVALID_STATUS"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Status must be one of")));
    }

    /**
     * Test: Empty orderIds list - should return HTTP 400
     */
    @Test
    public void testEmptyOrderIds() throws Exception {
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(),
            "SHIPPED"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("cannot be empty")));
    }

    /**
     * Test: Null orderIds - should return HTTP 400
     */
    @Test
    public void testNullOrderIds() throws Exception {
        String request = "{ \"orderIds\": null, \"newStatus\": \"SHIPPED\" }";

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());
    }

    /**
     * Test: Non-existent order - should record as failed
     */
    @Test
    public void testNonExistentOrder() throws Exception {
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(9999L),
            "SHIPPED"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successful", hasSize(0)))
                .andExpect(jsonPath("$.failed", hasSize(1)))
                .andExpect(jsonPath("$.failed[0].orderId", is(9999)))
                .andExpect(jsonPath("$.failed[0].reason", containsString("not found")));
    }

    /**
     * Test: Partial failure - mix of valid and invalid orders
     */
    @Test
    public void testPartialFailure() throws Exception {
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(1L, 9999L, 2L, 8888L, 3L),
            "SHIPPED"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successful", hasSize(3)))
                .andExpect(jsonPath("$.failed", hasSize(2)))
                .andExpect(jsonPath("$.failed[*].reason", hasItems(
                    containsString("not found"),
                    containsString("not found")
                )));
    }

    /**
     * Test: PENDING to PROCESSING transition (valid)
     */
    @Test
    public void testValidTransitionPendingToProcessing() throws Exception {
        // First, verify order 1 is PENDING
        // Then update to PROCESSING
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(1L),
            "PROCESSING"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successful", hasSize(1)))
                .andExpect(jsonPath("$.successful[0]", is(1)));
    }

    /**
     * Test: Cannot transition from DELIVERED (terminal state)
     */
    @Test
    public void testCannotTransitionFromDelivered() throws Exception {
        // Order 4 in sample data is DELIVERED
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(4L),
            "CANCELLED"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successful", hasSize(0)))
                .andExpect(jsonPath("$.failed", hasSize(1)))
                .andExpect(jsonPath("$.failed[0].reason", containsString("cannot change")));
    }

    /**
     * Test: Cannot transition from CANCELLED (terminal state)
     */
    @Test
    public void testCannotTransitionFromCancelled() throws Exception {
        // First cancel an order
        BulkStatusUpdateRequest cancelRequest = new BulkStatusUpdateRequest(
            Arrays.asList(5L),
            "CANCELLED"
        );
        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cancelRequest)))
                .andExpect(status().isOk());

        // Try to transition from CANCELLED
        BulkStatusUpdateRequest transitionRequest = new BulkStatusUpdateRequest(
            Arrays.asList(5L),
            "PROCESSING"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(transitionRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successful", hasSize(0)))
                .andExpect(jsonPath("$.failed", hasSize(1)))
                .andExpect(jsonPath("$.failed[0].reason", containsString("cannot change")));
    }

    /**
     * Test: Cannot set same status twice
     */
    @Test
    public void testCannotSetSameStatusTwice() throws Exception {
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(1L),
            "PENDING"  // Order 1 is already PENDING
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.failed", hasSize(1)))
                .andExpect(jsonPath("$.failed[0].reason", containsString("already has status")));
    }

    /**
     * Test: Multiple valid transitions
     */
    @Test
    public void testMultipleValidTransitions() throws Exception {
        // Update multiple orders through different valid transitions
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(1L, 2L, 3L),
            "SHIPPED"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successful", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.failed", hasSize(lessThanOrEqualTo(3))));
    }

    /**
     * Test: Large batch update
     */
    @Test
    public void testLargeBatchUpdate() throws Exception {
        List<Long> largeOrderList = Arrays.asList(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L);

        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            largeOrderList,
            "PROCESSING"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successful.length() + $.failed.length()",
                    is(largeOrderList.size())));
    }

    /**
     * Test: Response structure validation
     */
    @Test
    public void testResponseStructure() throws Exception {
        BulkStatusUpdateRequest request = new BulkStatusUpdateRequest(
            Arrays.asList(1L, 9999L),
            "PROCESSING"
        );

        mockMvc.perform(put("/api/orders/bulk-status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").hasJsonPath())
                .andExpect(jsonPath("$.successful").isArray())
                .andExpect(jsonPath("$.failed").isArray())
                .andExpect(jsonPath("$.failed[*].orderId").exists())
                .andExpect(jsonPath("$.failed[*].reason").exists());
    }
}

