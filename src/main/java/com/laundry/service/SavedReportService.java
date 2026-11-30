package com.laundry.service;

import com.laundry.dao.SavedReportDAO;
import com.laundry.model.SavedReport;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public class SavedReportService {
    public static final List<String> STATUSES = List.of(
            "RECEIVED","WASHING","PROCESSING","READY","COMPLETED","DELIVERED","CANCELLED");
    private final SavedReportDAO dao = new SavedReportDAO();

    public List<SavedReport> list(String search) throws SQLException { return dao.list(search); }
    public SavedReport find(long id) throws SQLException { return dao.find(id); }
    public void save(SavedReport report) throws SQLException { validate(report); dao.save(report); }
    public void delete(long id) throws SQLException { dao.delete(id); }

    public static void validate(SavedReport r) {
        if (r == null) throw new IllegalArgumentException("Report is required.");
        if (r.getTitle() == null || r.getTitle().isBlank()) throw new IllegalArgumentException("Report title is required.");
        if (r.getFromDate() == null || r.getToDate() == null) throw new IllegalArgumentException("Report dates are required.");
        if (r.getToDate().isBefore(r.getFromDate())) throw new IllegalArgumentException("The end date must not precede the start date.");
        String status = r.getOrderStatus() == null ? "" : r.getOrderStatus().trim().toUpperCase();
        if (!status.isEmpty() && !STATUSES.contains(status)) throw new IllegalArgumentException("Invalid order status.");
        r.setOrderStatus(status);
    }
}
