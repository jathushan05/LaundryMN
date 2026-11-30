package com.laundry.service;

import com.laundry.dao.DeliveryDAO;
import com.laundry.model.LaundryOrder;
import com.laundry.model.PickupDelivery;
import com.laundry.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

public class DeliveryService {
    private static final Set<String> STATUSES = Set.of("REQUESTED","SCHEDULED","PICKED_UP","PROCESSING","OUT_FOR_DELIVERY","DELIVERED","CANCELLED");
    private final DeliveryDAO deliveryDAO = new DeliveryDAO();
    private final OrderService orderService = new OrderService();

    public List<PickupDelivery> list(String status, String date, Long customerId) throws SQLException { return deliveryDAO.findAll(status, date, customerId); }
    public PickupDelivery get(long id, Long customerId) throws SQLException {
        PickupDelivery delivery = deliveryDAO.findById(id).orElseThrow(() -> new IllegalArgumentException("Pickup and delivery request not found."));
        if (customerId != null && !customerId.equals(delivery.getCustomerId())) throw new SecurityException("You cannot view another customer's delivery.");
        return delivery;
    }

    public PickupDelivery createCustomerRequest(PickupDelivery delivery, long customerId, long userId) throws SQLException {
        LaundryOrder order = orderService.get(delivery.getOrderId(), customerId);
        if (!"READY".equals(order.getStatus()) && !"COMPLETED".equals(order.getStatus())) {
            throw new IllegalArgumentException("Delivery can be requested only when the order is ready or completed.");
        }
        if (deliveryDAO.existsForOrder(order.getId())) {
            throw new IllegalArgumentException("A pickup/delivery request already exists for this order.");
        }
        delivery.setCustomerId(customerId);
        delivery.setRequestedByUserId(userId);
        delivery.setCoordinatorId(null);
        delivery.setPickupAt(null);
        delivery.setDeliveryAt(null);
        delivery.setStatus("REQUESTED");
        validate(delivery);
        return deliveryDAO.create(delivery);
    }

    public List<LaundryOrder> availableOrders(long customerId) throws SQLException {
        return deliveryDAO.availableOrders(customerId);
    }

    public void update(PickupDelivery delivery) throws SQLException {
        LaundryOrder order = orderService.get(delivery.getOrderId(), null);
        delivery.setCustomerId(order.getCustomerId());
        validate(delivery);
        if ("DELIVERED".equals(delivery.getStatus())
                && !"READY".equals(order.getStatus())
                && !"COMPLETED".equals(order.getStatus())) {
            throw new IllegalArgumentException("The order must be READY or COMPLETED before delivery.");
        }
        deliveryDAO.update(delivery);
        if ("DELIVERED".equals(delivery.getStatus()) && !"DELIVERED".equals(order.getStatus())) {
            orderService.updateStatus(delivery.getOrderId(), "DELIVERED");
        }
    }

    /** Permanently removes a cancelled pickup/delivery request. */
    public void delete(long id) throws SQLException {
        PickupDelivery delivery = get(id, null);
        if (!"CANCELLED".equals(delivery.getStatus())) throw new IllegalArgumentException("Only cancelled requests can be permanently deleted. Cancel the request first.");
        deliveryDAO.delete(id);
    }

    public void updateStatus(long id, String status) throws SQLException {
        if (!STATUSES.contains(status)) throw new IllegalArgumentException("Invalid pickup and delivery status.");
        PickupDelivery delivery = get(id, null);
        LaundryOrder order = orderService.get(delivery.getOrderId(), null);
        if ("DELIVERED".equals(status)
                && !"READY".equals(order.getStatus())
                && !"COMPLETED".equals(order.getStatus())) {
            throw new IllegalArgumentException("The order must be READY or COMPLETED before delivery.");
        }
        deliveryDAO.updateStatus(id, status);
        if ("DELIVERED".equals(status)) {
            orderService.updateStatus(delivery.getOrderId(), "DELIVERED");
        }
    }

    private void validate(PickupDelivery delivery) {
        if (delivery.getOrderId() == null) throw new IllegalArgumentException("Select an order.");
        if (ValidationUtil.blank(delivery.getPickupAddress()) || ValidationUtil.blank(delivery.getDeliveryAddress())) {
            throw new IllegalArgumentException("Pickup and delivery addresses are required.");
        }
        if (delivery.getPickupAt() != null && delivery.getDeliveryAt() != null && delivery.getDeliveryAt().isBefore(delivery.getPickupAt())) {
            throw new IllegalArgumentException("Delivery time cannot be before pickup time.");
        }
        if (!STATUSES.contains(delivery.getStatus())) throw new IllegalArgumentException("Invalid pickup and delivery status.");
    }
}
