package com.laundry.dao;

import com.laundry.model.DashboardStats;
import com.laundry.model.FinancialSummary;
import com.laundry.util.DatabaseUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class ReportDAO {
    public DashboardStats loadDashboard() throws SQLException {
        DashboardStats stats = new DashboardStats();
        try (Connection connection = DatabaseUtil.getConnection()) {
            stats.setTotalCustomers(longValue(connection, "SELECT COUNT(*) FROM customers WHERE account_status='ACTIVE'"));
            stats.setTotalOrders(longValue(connection, "SELECT COUNT(*) FROM laundry_orders"));
            stats.setPendingOrders(longValue(connection, "SELECT COUNT(*) FROM laundry_orders WHERE status IN ('RECEIVED','WASHING','PROCESSING','READY')"));
            stats.setCompletedOrders(longValue(connection, "SELECT COUNT(*) FROM laundry_orders WHERE status='COMPLETED'"));
            stats.setDeliveredOrders(longValue(connection, "SELECT COUNT(*) FROM laundry_orders WHERE status='DELIVERED'"));
            stats.setTotalRevenue(decimalValue(connection, "SELECT COALESCE(SUM(total_amount),0) FROM laundry_orders WHERE status IN ('COMPLETED','DELIVERED')"));
            stats.setMonthlyRevenue(decimalValue(connection, "SELECT COALESCE(SUM(total_amount),0) FROM laundry_orders WHERE status IN ('COMPLETED','DELIVERED') AND YEAR(received_at)=YEAR(CURRENT_DATE) AND MONTH(received_at)=MONTH(CURRENT_DATE)"));
            stats.setLowStockItems(longValue(connection, "SELECT COUNT(*) FROM inventory_items WHERE status='ACTIVE' AND quantity<=reorder_level"));
            stats.setScheduledDeliveries(longValue(connection, "SELECT COUNT(*) FROM pickup_delivery WHERE status IN ('REQUESTED','SCHEDULED','PICKED_UP','PROCESSING','OUT_FOR_DELIVERY')"));
            stats.setAverageRating(doubleValue(connection, "SELECT COALESCE(AVG(rating),0) FROM feedback_reviews WHERE moderation_status='APPROVED'"));
            stats.setMonthlyRevenueChart(monthlyRevenue(connection));
            stats.setOrderStatusChart(orderStatuses(connection));
            stats.setRatingChart(ratings(connection));
        }
        return stats;
    }

    /**
     * Credit: revenue of COMPLETED/DELIVERED orders received in the period (narrowed by the report's order status, if any).
     * Debit: stock-in transactions created in the period, valued at each item's unit price.
     */
    public FinancialSummary financialSummary(String from, String to, String status) throws SQLException {
        FinancialSummary summary = new FinancialSummary();
        String state = status == null ? "" : status.trim();
        String revenueSql = "SELECT COALESCE(SUM(total_amount),0),COALESCE(SUM(delivery_fee),0),COUNT(*) FROM laundry_orders " +
                "WHERE status IN ('COMPLETED','DELIVERED') AND (? IS NULL OR DATE(received_at)>=?) AND (? IS NULL OR DATE(received_at)<=?) AND (?='' OR status=?)";
        String purchaseSql = "SELECT i.item_name,i.unit,SUM(t.quantity) qty,i.unit_price,SUM(t.quantity)*i.unit_price amount " +
                "FROM inventory_transactions t JOIN inventory_items i ON i.inventory_id=t.inventory_id " +
                "WHERE t.transaction_type='STOCK_IN' AND (? IS NULL OR DATE(t.created_at)>=?) AND (? IS NULL OR DATE(t.created_at)<=?) " +
                "GROUP BY i.inventory_id,i.item_name,i.unit,i.unit_price ORDER BY amount DESC,i.item_name";
        try (Connection connection = DatabaseUtil.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(revenueSql)) {
                bindRange(statement, from, to);
                statement.setString(5, state);
                statement.setString(6, state);
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        summary.setCredit(rs.getBigDecimal(1));
                        summary.setDeliveryCharges(rs.getBigDecimal(2));
                        summary.setPaidOrders(rs.getLong(3));
                    }
                }
            }
            BigDecimal debit = BigDecimal.ZERO;
            try (PreparedStatement statement = connection.prepareStatement(purchaseSql)) {
                bindRange(statement, from, to);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        FinancialSummary.StockPurchase line = new FinancialSummary.StockPurchase();
                        line.setItemName(rs.getString(1));
                        line.setUnit(rs.getString(2));
                        line.setQuantity(rs.getBigDecimal(3));
                        line.setUnitPrice(rs.getBigDecimal(4));
                        line.setAmount(rs.getBigDecimal(5));
                        debit = debit.add(line.getAmount());
                        summary.getPurchases().add(line);
                    }
                }
            }
            summary.setDebit(debit);
            summary.setMonthly(monthlyBreakdown(connection, from, to, state));
        }
        return summary;
    }

    /** Revenue (credit) and stock purchases (debit) for every calendar month that has activity inside the period. */
    private java.util.List<FinancialSummary.MonthlyLine> monthlyBreakdown(Connection connection, String from, String to, String state) throws SQLException {
        Map<String, FinancialSummary.MonthlyLine> months = new java.util.TreeMap<>();
        String revenueSql = "SELECT DATE_FORMAT(received_at,'%Y-%m'),COUNT(*),COALESCE(SUM(total_amount),0) FROM laundry_orders " +
                "WHERE status IN ('COMPLETED','DELIVERED') AND (? IS NULL OR DATE(received_at)>=?) AND (? IS NULL OR DATE(received_at)<=?) AND (?='' OR status=?) " +
                "GROUP BY DATE_FORMAT(received_at,'%Y-%m')";
        String debitSql = "SELECT DATE_FORMAT(t.created_at,'%Y-%m'),COALESCE(SUM(t.quantity*i.unit_price),0) " +
                "FROM inventory_transactions t JOIN inventory_items i ON i.inventory_id=t.inventory_id " +
                "WHERE t.transaction_type='STOCK_IN' AND (? IS NULL OR DATE(t.created_at)>=?) AND (? IS NULL OR DATE(t.created_at)<=?) " +
                "GROUP BY DATE_FORMAT(t.created_at,'%Y-%m')";
        try (PreparedStatement statement = connection.prepareStatement(revenueSql)) {
            bindRange(statement, from, to);
            statement.setString(5, state);
            statement.setString(6, state);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FinancialSummary.MonthlyLine line = months.computeIfAbsent(rs.getString(1), key -> newMonth(key));
                    line.setOrders(rs.getLong(2));
                    line.setCredit(rs.getBigDecimal(3));
                }
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(debitSql)) {
            bindRange(statement, from, to);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FinancialSummary.MonthlyLine line = months.computeIfAbsent(rs.getString(1), key -> newMonth(key));
                    line.setDebit(rs.getBigDecimal(2));
                }
            }
        }
        return new java.util.ArrayList<>(months.values());
    }

    private static FinancialSummary.MonthlyLine newMonth(String key) {
        FinancialSummary.MonthlyLine line = new FinancialSummary.MonthlyLine();
        line.setMonth(key);
        return line;
    }

    public Map<String, Long> popularServices(String from, String to) throws SQLException {
        Map<String, Long> values = new LinkedHashMap<>();
        String sql = "SELECT service_name,SUM(quantity) total FROM vw_service_usage WHERE (? IS NULL OR order_date>=?) AND (? IS NULL OR order_date<=?) GROUP BY service_name ORDER BY total DESC";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            bindRange(statement, from, to);
            try (ResultSet rs = statement.executeQuery()) { while (rs.next()) values.put(rs.getString(1), rs.getLong(2)); }
        }
        return values;
    }

    public Map<String, BigDecimal> inventoryUsage(String from, String to) throws SQLException {
        Map<String, BigDecimal> values = new LinkedHashMap<>();
        String sql = "SELECT item_name,COALESCE(SUM(quantity_used),0) total FROM vw_inventory_usage WHERE (? IS NULL OR usage_date>=?) AND (? IS NULL OR usage_date<=?) GROUP BY item_name ORDER BY total DESC";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            bindRange(statement, from, to);
            try (ResultSet rs = statement.executeQuery()) { while (rs.next()) values.put(rs.getString(1), rs.getBigDecimal(2)); }
        }
        return values;
    }

    public Map<String, Long> deliveryPerformance(String from, String to) throws SQLException {
        Map<String, Long> values = new LinkedHashMap<>();
        String sql = "SELECT performance,COUNT(*) total FROM vw_delivery_performance WHERE (? IS NULL OR request_date>=?) AND (? IS NULL OR request_date<=?) GROUP BY performance ORDER BY total DESC";
        try (Connection connection = DatabaseUtil.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            bindRange(statement, from, to);
            try (ResultSet rs = statement.executeQuery()) { while (rs.next()) values.put(rs.getString(1), rs.getLong(2)); }
        }
        return values;
    }

    private Map<String, BigDecimal> monthlyRevenue(Connection connection) throws SQLException {
        Map<String, BigDecimal> values = new LinkedHashMap<>();
        String sql = "SELECT revenue_month,revenue FROM vw_monthly_revenue " +
                "WHERE STR_TO_DATE(CONCAT(revenue_month,'-01'),'%Y-%m-%d')>=DATE_SUB(CURRENT_DATE,INTERVAL 5 MONTH) ORDER BY revenue_month";
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet rs = statement.executeQuery()) {
            while (rs.next()) values.put(rs.getString(1), rs.getBigDecimal(2));
        }
        return values;
    }

    private Map<String, Long> orderStatuses(Connection connection) throws SQLException {
        Map<String, Long> values = new LinkedHashMap<>();
        String sql = "SELECT status,COUNT(*) total FROM laundry_orders GROUP BY status ORDER BY status";
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet rs = statement.executeQuery()) {
            while (rs.next()) values.put(rs.getString(1), rs.getLong(2));
        }
        return values;
    }

    private Map<Integer, Long> ratings(Connection connection) throws SQLException {
        Map<Integer, Long> values = new LinkedHashMap<>();
        for (int i = 1; i <= 5; i++) values.put(i, 0L);
        String sql = "SELECT rating,COUNT(*) total FROM feedback_reviews WHERE moderation_status='APPROVED' GROUP BY rating ORDER BY rating";
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet rs = statement.executeQuery()) {
            while (rs.next()) values.put(rs.getInt(1), rs.getLong(2));
        }
        return values;
    }

    private long longValue(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet rs = statement.executeQuery()) {
            rs.next(); return rs.getLong(1);
        }
    }

    private BigDecimal decimalValue(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet rs = statement.executeQuery()) {
            rs.next(); return rs.getBigDecimal(1);
        }
    }

    private double doubleValue(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet rs = statement.executeQuery()) {
            rs.next(); return rs.getDouble(1);
        }
    }

    private void bindRange(PreparedStatement statement, String from, String to) throws SQLException {
        LocalDate start = optionalDate(from);
        LocalDate end = optionalDate(to);
        setNullableDate(statement, 1, start);
        setNullableDate(statement, 2, start);
        setNullableDate(statement, 3, end);
        setNullableDate(statement, 4, end);
    }

    private LocalDate optionalDate(String value) {
        if (value == null || value.isBlank()) return null;
        return LocalDate.parse(value.trim());
    }

    private void setNullableDate(PreparedStatement statement, int index, LocalDate value) throws SQLException {
        if (value == null) statement.setNull(index, java.sql.Types.DATE);
        else statement.setObject(index, value);
    }
}
