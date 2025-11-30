# Implementation Notes - Part B

**Candidate Name:** Kenneth Kent Flores  
**Date:** November 30, 2025  
**Time Spent:** 3 hrs

---

## Section 1: Bug Fixes

### Issues Fixed

#### Fix #1: SQL injection in `searchByCustomerName`

**Original Problem:**
The backend was constructing a SQL string by concatenating untrusted user input directly into the query. This creates an SQL injection vulnerability that allows malicious users to inject SQL code into the database.

**Solution Implemented:**
Replaced the native SQL string with a parameterized Spring Data JPA query. Moved the logic to the repository. 

**Files Modified:**
- `OrderRepository.java` - added a `@Query` method for finding the customer name
- `OrderService.java` - updated logic to call the new repository method

**Reasoning:**
Parameterized queries to prevent SQL injections, utilize the framework's query safety and using the repository layer aligns with framework best practices.

**Trade-offs/Considerations:**
Less flexible and may consider other implementation if the complex searching is needed.
---

#### Fix #2: Performance Issue (N+1 problem & missing pagination)

**Original Problem:**
getAllOrders() fetched all orders,
**Solution Implemented:**
Replaced the native SQL string with a parameterized Spring Data JPA query. Moved the logic to the repository. 

**Files Modified:**
- `OrderRepository.java` - added a `@Query` method for finding the customer name
- `OrderService.java` - updated logic to call the new repository method

**Reasoning:**
Parameterized queries to prevent SQL injections, utilize the framework's query safety and using the repository layer aligns with framework best practices.

**Trade-offs/Considerations:**
Less flexible and may consider other implementation if the complex searching is needed.

---

#### Fix #3: Missing error Handling in Frontend API calls

**Original Problem:**
Frontend components called axios without `try/catch`. If the backend failed or there is an error in network requests, the UI showed no feedback and remained stuck in loading states. 
**Solution Implemented:**
Wrapped all axios calls (`fetchOrders`, `handleStatusChange`, `handleDelete`) in `try/catch/finally`. Added local `error` state. 
**Files Modified:**
- `OrderList.jsx` - updated api functions to use the try/catch/finally, added error state

**Reasoning:**
Users should receive feedback when a request fails and proper error handling prevents confusing states. 

**Trade-offs/Considerations:**
Error messages are in simple strings, could add retry logic 
---

## Section 2: New Feature Implementation

### Bulk Order Status Update

#### Backend Implementation

**Endpoint Created:**
- Method: `PUT`
- Path: `/api/orders/bulk-status`
- Request format: JSON with list of order IDs and new status
- Response format: BulkStatusUpdateResponse DTO that contains: successful: List of order IDs that were updated; failed: List of FailedOrderUpdate objects with order ID and reason of failure

**Key Components:**

1. **Controller Layer** (`OrderController.java`)
   - Accepts BulkStatusUpdateRequest with list of order IDs and target status
   - Returns BulkStatusUpdateResponse with success/failure tracking
   - Uses ResponseEntity.ok() for proper HTTP response

2. **Service Layer** (`OrderService.java`)
   - Iterates through order IDs and updates each one
   - Captures individual failures without stopping the batch
   - Returns detailed response

3. **Validation Logic**
   - Status parameter validated against allowed values like PENDING, PROCESSING, COMPLETED, CANCELLED
   - Order IDs validated before update
   - Empty list validation before processing
   - Handling of duplicate order ID

4. **Transaction Management**
   - @Transactional annotation on bulkUpdateStatus() method
   - Rollback behavior
   - Database consistency

**Error Handling:**
- Try-catch per order
- Detailed failure reasons
- HTTP 200 response
- Logging
- No null returns

---

#### Frontend Implementation

**Components Modified/Created:**
- `OrdersList` - Main component that manages the orders list, bulk selection and status updates
- `OrderRow` - Child component rendering individual order rows with checkboxes and status dropdown

**Key Features:**

1. **Bulk Selection UI**
   - Added checkbox in table header for "Select all" functionality
   - individual checkboxes for each order row that will be highlighted when selected with blue background
   - selection control panel appears when orders are selected that would show: count of selected orders, status dropdown to bulk update all selected orders, clear selection button to deselect all orders

2. **Status Update Functionality**
   - Individual updates: each order has a status dropdown that immediately updates via API call to /api/orders/{orderId}/status?status=NEW_STATUS
   - Bulk updates: dropdown in control panel sends multiple PUT requests using Promise.all() to update all orders
   - Supports 5 status options: PENDING, PROCESSING, SHIPPED, DELIVERED, CANCELLED

3. **Optimistic Updates**
   - UI updates immediately when user changes status or bulk updates
   - If API call fails, the component reverts to previous state
   - Users can continue to interact with the UI while it is updating 

4. **User Feedback**
   - Success messages: Silent success on individual status changes, bulk updates success indicated through automatic selection clearing
   - Error messages: Error banner displayed at top, shows specific error type

**State Management:**
orders - Array of all fetched orders - useState (type)
loading - Loading state for initial fetch - boolean (type)
searchTerm - search input value - string
error - current error message display - string or null
selectedOrderIds - set of selected order IDs - Set
bulkUpdateLoading - Loading state for bulk operations - boolean

Flow of the state:
1. component mounts to fetchOrders() called -> sets (loading = true)
2. API response will be parsed -> setOrders() -> loading = false
3. User selects the order -> selectedOrderIds updated via Set operations
4. User changes the status -> optimistic update to orders and API call
5. On error - the state will be reverted or fetchOrders() is called to sync with the server
6. After the bulk update success -> selectedOrderIds cleared automatically 
---

## Section 3: Testing

**Manual Testing Performed:**
- [OK] Bulk selection works with multiple orders
- [OK] Status updates succeed for valid transitions
- [OK] Validation prevents invalid status changes
- [OK] Error messages display correctly
- [OK] UI updates optimistically
- [OK] Rollback works on error
- [OK] [Other test cases]

**Test Scenarios Covered:**
1. Select -> Update -> Success -> UI refresh - Result: [Pass]
2. Select -> Update -> Backend error -> Rollback - Result: [Pass]
3. Attempt invalid status - Result: [Pass]

---

## Section 4: Assumptions & Design Decisions

1. **[Assumption/Decision]**
   - Assumption: Status transitions follow simple rules like any status allowed
   - Reasoning: Requirements didn't specify the business workflow
   
2. **[Assumption/Decision]**
   - Decision: used optimistic UI updates
   - Reasoning: Improves UX responsiveness and aligns with modern UI patterns

3. **[Assumption/Decision]**
   - Decision: Exposed a single bulk endpoint instead of updating the orders one by one
   - Reasoning: Ensures atomic updates

---

## Section 5: Known Limitations & Future Improvements

**Current Limitations:**
1. Pagination defaults are fixed to page 0 and size 20
2. No retry logic in the frontend if there is a failed updates
3. Error messages could be more refined

**If I Had More Time, I Would:**
1. Support filtering, sorting and server-side search
2. Add role-based access control for order modifications
3. Implement delete-confirmation modals and undo functionality

---

## Section 6: Code Quality Checklist

- [OK] Code follows consistent style
- [OK] Meaningful variable/function names used
- [OK] Comments added where necessary
- [OK] No console.log() statements left in production code
- [OK] Error handling is comprehensive
- [OK] Code is DRY (Don't Repeat Yourself)
- [OK] Functions are single-purpose
- [OK] No hardcoded values (used constants where appropriate)

---

## Additional Notes

[Any other information you want to share about your implementation]
