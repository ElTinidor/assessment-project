import React, { useState, useEffect } from 'react';
import axios from 'axios';

// Issue: Component does too much, should be broken down
function OrdersList() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [error, setError] = useState(null);
  const [selectedOrderIds, setSelectedOrderIds] = useState(new Set());
  const [bulkUpdateLoading, setBulkUpdateLoading] = useState(false);

  // Issue: No error handling, no cleanup
  useEffect(() => {
    fetchOrders();
  }, []);

  // Issue: Fetches all orders every time, no caching
  const fetchOrders = async () => {
    try {
      setLoading(true);
      setError(null);
      const response = await axios.get('http://localhost:8080/api/orders');
      console.log('API Response:', response);
      console.log('Response data:', response.data);
      
      // Handle various response formats
      let ordersData = [];
      if (Array.isArray(response.data)) {
        ordersData = response.data;
      } else if (response.data && typeof response.data === 'object') {
        // Check for wrapped response (e.g., { data: [...], content: [...], _embedded: {...} })
        ordersData = response.data.data || response.data.content || response.data._embedded?.orders || [];
      }
      
      console.log('Parsed orders:', ordersData);
      setOrders(ordersData);
    } catch (error) {
      setError(`Failed to fetch orders: ${error.message}`);
      console.error('Fetch orders error:', error);
      setOrders([]); // Set empty array on error
    } finally {
      setLoading(false);
    }
  };

  // Issue: Filtering happens on every render, should use useMemo
  const filteredOrders = Array.isArray(orders) ? orders.filter(order => 
    order?.customerName?.toLowerCase().includes(searchTerm.toLowerCase())
  ) : [];

  // Handle individual checkbox selection
  const handleSelectOrder = (orderId) => {
    setSelectedOrderIds(prev => {
      const newSet = new Set(prev);
      if (newSet.has(orderId)) {
        newSet.delete(orderId);
      } else {
        newSet.add(orderId);
      }
      return newSet;
    });
  };

  // Handle select all checkbox
  const handleSelectAll = () => {
    if (selectedOrderIds.size === filteredOrders.length) {
      setSelectedOrderIds(new Set());
    } else {
      setSelectedOrderIds(new Set(filteredOrders.map(order => order.id)));
    }
  };

  // Handle bulk status update with optimistic updates
  const handleBulkStatusUpdate = async (newStatus) => {
    if (selectedOrderIds.size === 0) {
      setError('Please select at least one order');
      return;
    }

    const selectedIds = Array.from(selectedOrderIds);
    
    // Optimistic update
    const updatedOrders = orders.map(order => 
      selectedIds.includes(order.id) ? { ...order, status: newStatus } : order
    );
    setOrders(updatedOrders);
    setBulkUpdateLoading(true);
    setError(null);

    try {
      // Update all selected orders using the correct endpoint
      await Promise.all(
        selectedIds.map(orderId =>
          axios.put(
            `http://localhost:8080/api/orders/${orderId}/status`,
            null,
            { params: { status: newStatus } }
          )
        )
      );
      setSelectedOrderIds(new Set());
    } catch (error) {
      setError(`Failed to update ${selectedIds.length} order(s). Please try again.`);
      console.error('Bulk update error:', error);
      // Revert optimistic update on failure
      fetchOrders();
    } finally {
      setBulkUpdateLoading(false);
    }
  };

  // Issue: No optimistic updates, no error feedback
  const handleStatusChange = async (orderId, newStatus) => {
    setError(null);

    // Store previous orders in case we need to revert
    const previousOrders = orders;

    // Optimistic update
    setOrders(prevOrders => 
      prevOrders.map(order => 
        order.id === orderId ? { ...order, status: newStatus } : order
      )
    );

    try {
      // Use the correct API endpoint with query parameter
      await axios.put(
        `http://localhost:8080/api/orders/${orderId}/status`,
        null,
        { params: { status: newStatus } }
      );
      console.log(`Order ${orderId} status updated to ${newStatus}`);
    } catch (error) {
      setError(`Failed to update order status: ${error.message}`);
      console.error('Update status error:', error);
      // Revert to previous orders on error
      setOrders(previousOrders);
    }
  };

  // Issue: No confirmation, no error handling
  const handleDelete = async (orderId) => {
    const confirmed = window.confirm('Are you sure you want to delete this order?');
    if (!confirmed) return;

    try { 
      setLoading(true);
      setError(null);
      await axios.delete(`http://localhost:8080/api/orders/${orderId}`);
      fetchOrders();
    } catch (error) {
      setError('Failed to delete order');
      console.error('Delete order error:', error);
    } finally {
      setLoading(false);
    }

  };

  // Issue: Inline styles, no proper loading state UI
  if (loading) return <div>Loading...</div>;

  return (
    <div style={{ padding: '20px' }}>
      <h1>Orders Management</h1>
      
      {/* Display error messages */}
      {error && (
        <div style={{ 
          padding: '12px', 
          marginBottom: '20px', 
          backgroundColor: '#f8d7da', 
          color: '#721c24',
          border: '1px solid #f5c6cb',
          borderRadius: '4px'
        }}>
          {error}
        </div>
      )}
      
      {/* Issue: Uncontrolled input, updates on every keystroke without debounce */}
      <input
        type="text"
        placeholder="Search by customer name"
        onChange={(e) => setSearchTerm(e.target.value)}
        style={{ 
          marginBottom: '20px', 
          padding: '8px',
          width: '300px',
          fontSize: '14px'
        }}
      />

      {/* Bulk Update Controls */}
      {selectedOrderIds.size > 0 && (
        <div style={{ 
          marginBottom: '20px', 
          padding: '15px',
          backgroundColor: '#e7f3ff',
          border: '1px solid #b3d9ff',
          borderRadius: '4px',
          display: 'flex',
          alignItems: 'center',
          gap: '15px'
        }}>
          <span style={{ fontWeight: 'bold' }}>
            {selectedOrderIds.size} order{selectedOrderIds.size !== 1 ? 's' : ''} selected
          </span>
          
          <select 
            id="bulkStatusSelect"
            onChange={(e) => {
              if (e.target.value) {
                handleBulkStatusUpdate(e.target.value);
                e.target.value = '';
              }
            }}
            style={{
              padding: '6px 8px',
              border: '1px solid #ddd',
              borderRadius: '4px',
              fontSize: '14px'
            }}
          >
            <option value="">-- Update Status To --</option>
            <option value="PENDING">Pending</option>
            <option value="PROCESSING">Processing</option>
            <option value="SHIPPED">Shipped</option>
            <option value="DELIVERED">Delivered</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
          
          <button
            onClick={() => setSelectedOrderIds(new Set())}
            disabled={bulkUpdateLoading}
            style={{
              padding: '6px 12px',
              backgroundColor: '#6c757d',
              color: 'white',
              border: 'none',
              borderRadius: '4px',
              cursor: bulkUpdateLoading ? 'not-allowed' : 'pointer',
              fontSize: '14px',
              opacity: bulkUpdateLoading ? 0.6 : 1
            }}
          >
            Clear Selection
          </button>
          
          {bulkUpdateLoading && <span style={{ color: '#0c5460' }}>Updating...</span>}
        </div>
      )}

      {/* Issue: No virtualization for large lists */}
      <table style={{ 
        width: '100%', 
        borderCollapse: 'collapse',
        backgroundColor: 'white',
        boxShadow: '0 2px 4px rgba(0,0,0,0.1)'
      }}>
        <thead>
          <tr style={{ backgroundColor: '#f8f9fa' }}>
            <th style={{ 
              border: '1px solid #ddd', 
              padding: '12px',
              textAlign: 'center',
              width: '40px'
            }}>
              <input 
                type="checkbox"
                checked={selectedOrderIds.size === filteredOrders.length && filteredOrders.length > 0}
                onChange={handleSelectAll}
                title="Select all orders"
              />
            </th>
            <th style={{ 
              border: '1px solid #ddd', 
              padding: '12px',
              textAlign: 'left'
            }}>Order ID</th>
            <th style={{ 
              border: '1px solid #ddd', 
              padding: '12px',
              textAlign: 'left'
            }}>Customer</th>
            <th style={{ 
              border: '1px solid #ddd', 
              padding: '12px',
              textAlign: 'left'
            }}>Status</th>
            <th style={{ 
              border: '1px solid #ddd', 
              padding: '12px',
              textAlign: 'right'
            }}>Total</th>
            <th style={{ 
              border: '1px solid #ddd', 
              padding: '12px',
              textAlign: 'center'
            }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {/* Issue: Key should not use index */}
          {filteredOrders.map((order, index) => (
            <OrderRow
              key={order.id || index}
              order={order}
              isSelected={selectedOrderIds.has(order.id)}
              onSelect={handleSelectOrder}
              onStatusChange={handleStatusChange}
              onDelete={handleDelete}
            />
          ))}
        </tbody>
      </table>

      {filteredOrders.length === 0 && (
        <div style={{ 
          padding: '40px', 
          textAlign: 'center',
          color: '#666'
        }}>
          No orders found
        </div>
      )}
    </div>
  );
}

// Issue: Creates new functions on every render (prop drilling)
function OrderRow({ order, isSelected, onSelect, onStatusChange, onDelete }) {
  return (
    <tr style={{ 
      borderBottom: '1px solid #eee',
      backgroundColor: isSelected ? '#e7f3ff' : 'transparent'
    }}>
      <td style={{ 
        border: '1px solid #ddd', 
        padding: '12px',
        textAlign: 'center'
      }}>
        <input 
          type="checkbox"
          checked={isSelected}
          onChange={() => onSelect(order.id)}
        />
      </td>
      <td style={{ 
        border: '1px solid #ddd', 
        padding: '12px'
      }}>{order.id}</td>
      <td style={{ 
        border: '1px solid #ddd', 
        padding: '12px'
      }}>{order.customerName}</td>
      <td style={{ 
        border: '1px solid #ddd', 
        padding: '12px'
      }}>
        {/* Issue: Hardcoded status options, no validation */}
        <select
          value={order.status || 'PENDING'}
          onChange={(e) => onStatusChange(order.id, e.target.value)}
          style={{
            padding: '6px 8px',
            border: '1px solid #ddd',
            borderRadius: '4px',
            fontSize: '14px'
          }}
        >
          <option value="PENDING">Pending</option>
          <option value="PROCESSING">Processing</option>
          <option value="SHIPPED">Shipped</option>
          <option value="DELIVERED">Delivered</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
      </td>
      <td style={{ 
        border: '1px solid #ddd', 
        padding: '12px',
        textAlign: 'right'
      }}>
        {/* Issue: No number formatting, assumes total exists */}
        ${order.total}
      </td>
      <td style={{ 
        border: '1px solid #ddd', 
        padding: '12px',
        textAlign: 'center'
      }}>
        {/* Issue: Inconsistent styling, no accessibility */}
        <button 
          onClick={() => onDelete(order.id)}
          style={{
            padding: '6px 12px',
            backgroundColor: '#dc3545',
            color: 'white',
            border: 'none',
            borderRadius: '4px',
            cursor: 'pointer',
            fontSize: '14px'
          }}
        >
          Delete
        </button>
      </td>
    </tr>
  );
}

export default OrdersList;
