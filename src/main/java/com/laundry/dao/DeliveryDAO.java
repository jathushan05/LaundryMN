package com.laundry.dao;

import com.laundry.model.PickupDelivery;
import com.laundry.util.DatabaseUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DeliveryDAO {
    public List<PickupDelivery> findAll(String status, String date, Long customerId) throws SQLException {
        List<PickupDelivery> requests = new ArrayList<>();
        String sql = "SELECT pd.*,c.full_name customer_name,o.order_number,u.full_name coordinator_name,ru.full_name requester_name FROM pickup_delivery pd " +
                "JOIN customers c ON c.customer_id=pd.customer_id JOIN laundry_orders o ON o.order_id=pd.order_id " +
                "LEFT JOIN users u ON u.user_id=pd.coordinator_id LEFT JOIN users ru ON ru.user_id=pd.requested_by_user_id WHERE (? IS NULL OR pd.status=?) " +
                "AND (? IS NULL OR DATE(pd.pickup_at)=? OR DATE(pd.delivery_at)=?) AND (? IS NULL OR pd.customer_id=?) " +
                "ORDER BY COALESCE(pd.pickup_at,pd.created_at) DESC";
        String stateValue = value(status);
        String state = stateValue.isEmpty() ? null : stateValue.toUpperCase();
        String dateValue = value(date);
        LocalDate day = dateValue.isEmpty() ? null : LocalDate.parse(dateValue);
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            setNullableString(statement, 1, state);
            setNullableString(statement, 2, state);
            setNullableDate(statement, 3, day);
            setNullableDate(statement, 4, day);
            setNullableDate(statement, 5, day);
            if (customerId == null) statement.setNull(6, java.sql.Types.BIGINT); else statement.setLong(6, customerId);
            if (customerId == null) statement.setNull(7, java.sql.Types.BIGINT); else statement.setLong(7, customerId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) requests.add(map(rs));
            }
        }
        return requests;
    }

    public Optional<PickupDelivery> findById(long id) throws SQLException {
        String sql = "SELECT pd.*,c.full_name customer_name,o.order_number,u.full_name coordinator_name,ru.full_name requester_name FROM pickup_delivery pd " +
                "JOIN customers c ON c.customer_id=pd.customer_id JOIN laundry_orders o ON o.order_id=pd.order_id " +
                "LEFT JOIN users u ON u.user_id=pd.coordinator_id LEFT JOIN users ru ON ru.user_id=pd.requested_by_user_id WHERE pd.pickup_delivery_id=?";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public PickupDelivery create(PickupDelivery delivery) throws SQLException {
        String sql = "INSERT INTO pickup_delivery(customer_id,order_id,pickup_at,delivery_at,pickup_address,delivery_address,requested_by_user_id,coordinator_id,status,notes) VALUES(?,?,?,?,?,?,?,?,?,?)";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindCreate(statement, delivery);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Unable to create pickup and delivery request.");
                delivery.setId(keys.getLong(1));
            }
            return delivery;
        }
    }

    public void update(PickupDelivery delivery) throws SQLException {
        String sql = "UPDATE pickup_delivery SET customer_id=?,order_id=?,pickup_at=?,delivery_at=?,pickup_address=?,delivery_address=?,coordinator_id=?,status=?,notes=? WHERE pickup_delivery_id=?";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, delivery);
            statement.setLong(10, delivery.getId());
            if (statement.executeUpdate() == 0) throw new SQLException("Pickup and delivery request not found.");
        }
    }

    public void updateAddresses(long id, String pickupAddress, String deliveryAddress) throws SQLException {
        String sql = "UPDATE pickup_delivery SET pickup_address=?, delivery_address=? WHERE pickup_delivery_id=?";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pickupAddress);
            statement.setString(2, deliveryAddress);
            statement.setLong(3, id);
            statement.executeUpdate();
        }
    }

    public void updateAddressesByOrderId(long orderId, String pickupAddress, String deliveryAddress) throws SQLException {
        String sql = "UPDATE pickup_delivery SET pickup_address=COALESCE(NULLIF(?,''), pickup_address), delivery_address=? WHERE order_id=?";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pickupAddress);
            statement.setString(2, deliveryAddress);
            statement.setLong(3, orderId);
            statement.executeUpdate();
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM pickup_delivery WHERE pickup_delivery_id=? AND status='CANCELLED'";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            if (statement.executeUpdate() == 0) throw new SQLException("Cancelled pickup and delivery request not found.");
        }
    }

    public void updateStatus(long id, String status) throws SQLException {
        String sql = "UPDATE pickup_delivery SET status=? WHERE pickup_delivery_id=?";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setLong(2, id);
            if (statement.executeUpdate() == 0) throw new SQLException("Pickup and delivery request not found.");
        }
    }

    private void bindCreate(PreparedStatement statement, PickupDelivery delivery) throws SQLException {
        statement.setLong(1, delivery.getCustomerId());
        statement.setLong(2, delivery.getOrderId());
        statement.setObject(3, delivery.getPickupAt());
        statement.setObject(4, delivery.getDeliveryAt());
        statement.setString(5, delivery.getPickupAddress());
        statement.setString(6, delivery.getDeliveryAddress());
        if (delivery.getRequestedByUserId() == null) statement.setNull(7, java.sql.Types.BIGINT);
        else statement.setLong(7, delivery.getRequestedByUserId());
        if (delivery.getCoordinatorId() == null) statement.setNull(8, java.sql.Types.BIGINT);
        else statement.setLong(8, delivery.getCoordinatorId());
        statement.setString(9, delivery.getStatus());
        statement.setString(10, delivery.getNotes());
    }

    private void bind(PreparedStatement statement, PickupDelivery delivery) throws SQLException {
        statement.setLong(1, delivery.getCustomerId());
        statement.setLong(2, delivery.getOrderId());
        statement.setObject(3, delivery.getPickupAt());
        statement.setObject(4, delivery.getDeliveryAt());
        statement.setString(5, delivery.getPickupAddress());
        statement.setString(6, delivery.getDeliveryAddress());
        if (delivery.getCoordinatorId() == null) statement.setNull(7, java.sql.Types.BIGINT); else statement.setLong(7, delivery.getCoordinatorId());
        statement.setString(8, delivery.getStatus());
        statement.setString(9, delivery.getNotes());
    }

    public boolean existsForOrder(long orderId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM pickup_delivery WHERE order_id=? AND status<>'CANCELLED'";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, orderId);
            try (ResultSet rs = statement.executeQuery()) { rs.next(); return rs.getLong(1) > 0; }
        }
    }

    public List<com.laundry.model.LaundryOrder> availableOrders(long customerId) throws SQLException {
        List<com.laundry.model.LaundryOrder> orders = new ArrayList<>();
        String sql = "SELECT o.order_id,o.order_number,o.customer_id,o.status,o.total_amount,o.received_at,o.expected_completion_date " +
                "FROM laundry_orders o LEFT JOIN pickup_delivery pd ON pd.order_id=o.order_id AND pd.status<>'CANCELLED' " +
                "WHERE o.customer_id=? AND o.status IN ('READY','COMPLETED') AND pd.order_id IS NULL ORDER BY o.received_at DESC";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, customerId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    com.laundry.model.LaundryOrder o = new com.laundry.model.LaundryOrder();
                    o.setId(rs.getLong("order_id")); o.setOrderNumber(rs.getString("order_number"));
                    o.setCustomerId(rs.getLong("customer_id")); o.setStatus(rs.getString("status"));
                    o.setTotalAmount(rs.getBigDecimal("total_amount"));
                    o.setReceivedAt(rs.getTimestamp("received_at").toLocalDateTime());
                    o.setExpectedCompletionDate(rs.getDate("expected_completion_date").toLocalDate());
                    orders.add(o);
                }
            }
        }
        return orders;
    }

    private PickupDelivery map(ResultSet rs) throws SQLException {
        PickupDelivery delivery = new PickupDelivery();
        delivery.setId(rs.getLong("pickup_delivery_id"));
        delivery.setCustomerId(rs.getLong("customer_id"));
        delivery.setCustomerName(rs.getString("customer_name"));
        delivery.setOrderId(rs.getLong("order_id"));
        delivery.setOrderNumber(rs.getString("order_number"));
        delivery.setPickupAt(rs.getTimestamp("pickup_at") == null ? null : rs.getTimestamp("pickup_at").toLocalDateTime());
        delivery.setDeliveryAt(rs.getTimestamp("delivery_at") == null ? null : rs.getTimestamp("delivery_at").toLocalDateTime());
        delivery.setPickupAddress(rs.getString("pickup_address"));
        delivery.setDeliveryAddress(rs.getString("delivery_address"));
        long coordinatorId = rs.getLong("coordinator_id");
        delivery.setCoordinatorId(rs.wasNull() ? null : coordinatorId);
        delivery.setCoordinatorName(rs.getString("coordinator_name"));
        long requesterId = rs.getLong("requested_by_user_id");
        delivery.setRequestedByUserId(rs.wasNull() ? null : requesterId);
        delivery.setStatus(rs.getString("status"));
        delivery.setNotes(rs.getString("notes"));
        delivery.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return delivery;
    }

    private String value(String value) { return value == null ? "" : value.trim(); }

    private void setNullableString(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null) statement.setNull(index, java.sql.Types.VARCHAR);
        else statement.setString(index, value);
    }

    private void setNullableDate(PreparedStatement statement, int index, LocalDate value) throws SQLException {
        if (value == null) statement.setNull(index, java.sql.Types.DATE);
        else statement.setObject(index, value);
    }
}
