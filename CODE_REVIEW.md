# Code Review - Part A

**Candidate Name:** Kenneth Kent Flores 
**Date:** November 30, 2025

## Instructions
Document 5-7 significant issues you've identified in the codebase. For each issue, provide:
1. Location (file and line number)
2. Issue description
3. Impact/why it matters
4. Suggested fix

---

## Issue #1: Backend: SQL Injection in Customer Search

**Location:** `OrderService.java:42-45`

**Issue Description:**
The `searchByCustomerName()` method concatenates user input directly into a native SQL query without parameterization:
```java
public List<Order> searchByCustomerName(String customerName) {
    String sql = "SELECT * FROM orders WHERE customer_name = '" + customerName + "'";
    Query query = entityManager.createNativeQuery(sql, Order.class);
    return query.getResultList();
}
```
**Impact:**
SQL Injection, attackers can bypass filters or modify/delete tables

**Suggested Fix:**
Use parameterized queries with Spring Data JPA:
```java
// Add to OrderRepository interface
@Query("SELECT o FROM Order o WHERE o.customerName = ?1")
List<Order> findByCustomerName(String customerName);

// Use in service
public List<Order> searchByCustomerName(String customerName) {
    return orderRepository.findByCustomerName(customerName);
}
```
---

## Issue #2: Backend: N+1 queries and missing pagination in getAllOrders

**Location:** `OrderService.java:24-30`; `OrderController.java:18-21`

**Issue Description:**
getAllOrders() loads all orders, then forces lazy loading of items in a loop, causing N+1 queries. Also, the controller returns all orders without pagination. 

**Impact:**
Poor performance like 1 query for orders + N queries for items, no pagination - high memory usage and slow response

**Suggested Fix:**
Use a JOIN FETCH query and introduce pagination

---

## Issue #3: Backend: Missing input validation (Data integrity & Rules)

**Location:** `OrderController.java:37`; `OrderController.java:47`

**Issue Description:**
Request bodies and parameters are accepted without validations. Like the customerName can be null, status is any arbitrary string, total can be negative or null

**Impact:**
Invalid data stored in database; harder to debug if there are corrupt data

**Suggested Fix:**
Add Bean Validation on the entity or DTO and validate in the controller.
---

## Issue #4: Backend: Missing Transaction Management for Creating Orders

**Location:** `OrderService.java:49-59` (createOrder)

**Issue Description:**
The service saves the Order and then loops over OrderItems and saves them individually. If any time save fails, the order may remain persisted without all its items. 

**Impact:**
Inconsistent database state, Orders without items
**Suggested Fix:**
Use @Transactional and proper cascading for the atomic persistence. 
```java
// Service
@Transactional
public Order createOrder(Order order) {
    for (OrderItem item : order.getOrderItems()) {
        item.setOrder(order);
    }

    return orderRepository.save(order); // cascades items
}
```
---

## Issue #5: Frontend: Missing Error Handling in API calls

**Location:** `src/components/OrdersList.jsx:16-21` (fetchOrders), handleStatusChange, handleDelete

**Issue Description:**
Axios calls are made without try/catch. If the request fails, the users receive no error message. The loading state might not be reset and the related operations like status updates and delete function lacks error handling.

**Impact:**
UI may get stuck in laoding states, Errors fail silently (difficulty in debugging), no clear feedback when backend is down 
**Suggested Fix:**
Wrap all API calls in try/catch/finally and track an error state
---

## Additional Issues (Optional)

### Issue #6: Frontend: Inefficient Searching & Filtering

**Location:** `src/components/OrdersList.jsx:52` (search input and filtering)

**Issue Description:**
The search input updates searchTerm on every keystroke and filteredOrders is computed on every render with orders.filter()
**Impact:**
Laggy typing experience with large datasets and reduced responsiveness
**Suggested Fix:**
Debounce the search input and memoize filteredOrders based on orders and searchTerm
---

## Overall Code Quality Assessment

**Strengths:**
- Good separation of concerns (Controller -> Service -> Repository), making the codebase easier to navigate
- Readable frontend component structure, straightforward usage of state
- Functional CRUD flow for both frontend and backend where orders can be created, viewed, updated, and deleted end to end. 
- Consistency in using Axios and API endpoints on the frontend
- Overall code clarity on both layers, it is easy for a new developer to understand the system quickly. Easy to setup as well. 

**Priority Areas for Improvement:**
1. Hardening of the security - vulnerable to SQL injection in backend search method, lack of validation on the system (backend: entity fields; frontend: displays)
2. Performance and scalability - query problem and missing pagination, full list refetching after individual row updates
3. Error handling - frontend api calls lack try/catch that would cause silent failures
