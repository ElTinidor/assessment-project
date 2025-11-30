package com.assessment.order.service;

import com.assessment.order.dto.BulkStatusUpdateRequest;
import com.assessment.order.dto.BulkStatusUpdateResponse;
import com.assessment.order.exception.InvalidStatusTransitionException;
import com.assessment.order.model.Order;
import com.assessment.order.model.OrderItem;
import com.assessment.order.repository.OrderRepository;
import com.assessment.order.repository.OrderItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.List;
import java.util.Optional;

@Service
public class OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

    private static final String[] VALID_STATUSES = {"PENDING", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED"};

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private EntityManager entityManager;

    // Issue: N+1 query problem - loads items separately for each order
    public Page<Order> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }

    public Order getOrderById(Long id) {
        // Issue: Returns null instead of throwing exception
        return orderRepository.findById(id).orElse(null);
    }

    // Issue: SQL injection vulnerability - concatenating user input directly
    public List<Order> searchByCustomerName(String customerName) {
        return orderRepository.findByCustomerName(customerName);
    }

    // Issue: No transaction management, partial saves possible
    public Order createOrder(Order order) {
        Order savedOrder = orderRepository.save(order);
        
        // If this fails, order is saved but items aren't
        for (OrderItem item : order.getOrderItems()) {
            item.setOrder(savedOrder);
            orderItemRepository.save(item);
        }
        
        return savedOrder;
    }

    // Issue: No validation, no status transition rules
    public Order updateOrder(Order order) {
        return orderRepository.save(order);
    }

    // Issue: No check if order exists, no cascade delete handling
    public void deleteOrder(Long id) {
        orderRepository.deleteById(id);
    }

    // Issue: Inefficient - loads entire order to calculate total
    public Double calculateOrderTotal(Long orderId) {
        Order order = getOrderById(orderId);
        double total = 0;
        for (OrderItem item : order.getOrderItems()) {
            total += item.getPrice() * item.getQuantity();
        }
        return total;
    }

    @Transactional
    public BulkStatusUpdateResponse bulkUpdateStatus(BulkStatusUpdateRequest request) {
        logger.info("Starting bulk status update for {} orders to status: {}",
                   request.getOrderIds().size(), request.getNewStatus());

        BulkStatusUpdateResponse response = new BulkStatusUpdateResponse();

        // Validate the new status
        if (!isValidStatus(request.getNewStatus())) {
            logger.error("Invalid status provided: {}", request.getNewStatus());
            throw new IllegalArgumentException("Invalid status: " + request.getNewStatus());
        }

        // Process each order
        for (Long orderId : request.getOrderIds()) {
            try {
                logger.debug("Processing order ID: {}", orderId);

                // Fetch the order
                Optional<Order> orderOptional = orderRepository.findById(orderId);

                if (!orderOptional.isPresent()) {
                    logger.warn("Order not found: {}", orderId);
                    response.addFailed(orderId, "Order not found");
                    continue;
                }

                Order order = orderOptional.get();

                // Validate status transition
                validateStatusTransition(orderId, order.getStatus(), request.getNewStatus());

                // Update status
                order.setStatus(request.getNewStatus());
                orderRepository.save(order);

                response.addSuccessful(orderId);
                logger.info("Successfully updated order {} to status {}", orderId, request.getNewStatus());

            } catch (InvalidStatusTransitionException e) {
                logger.warn("Invalid status transition for order {}: {}", orderId, e.getMessage());
                response.addFailed(orderId, e.getMessage());
            } catch (Exception e) {
                logger.error("Unexpected error updating order {}: {}", orderId, e.getMessage(), e);
                response.addFailed(orderId, "Error updating status: " + e.getMessage());
            }
        }

        logger.info("Bulk status update completed. Successful: {}, Failed: {}",
                   response.getSuccessful().size(), response.getFailed().size());

        return response;
    }

    private boolean isValidStatus(String status) {
        if (status == null) {
            return false;
        }
        for (String validStatus : VALID_STATUSES) {
            if (validStatus.equals(status)) {
                return true;
            }
        }
        return false;
    }


    private void validateStatusTransition(Long orderId, String currentStatus, String newStatus) {
        if ("CANCELLED".equals(currentStatus)) {
            throw new InvalidStatusTransitionException(
                orderId, currentStatus, newStatus
            );
        }

        if (currentStatus.equals(newStatus)) {
            throw new InvalidStatusTransitionException(
                String.format("Order %d already has status '%s'", orderId, currentStatus)
            );
        }

        switch (currentStatus) {
            case "PENDING":
                if (!("PROCESSING".equals(newStatus) || "CANCELLED".equals(newStatus))) {
                    throw new InvalidStatusTransitionException(orderId, currentStatus, newStatus);
                }
                break;
            case "PROCESSING":
                if (!("SHIPPED".equals(newStatus) || "CANCELLED".equals(newStatus))) {
                    throw new InvalidStatusTransitionException(orderId, currentStatus, newStatus);
                }
                break;
            case "SHIPPED":
                if (!("DELIVERED".equals(newStatus) || "CANCELLED".equals(newStatus))) {
                    throw new InvalidStatusTransitionException(orderId, currentStatus, newStatus);
                }
                break;
            case "DELIVERED":
                throw new InvalidStatusTransitionException(orderId, currentStatus, newStatus);
            default:
                throw new InvalidStatusTransitionException(
                    String.format("Unknown status: %s", currentStatus)
                );
        }
    } }
