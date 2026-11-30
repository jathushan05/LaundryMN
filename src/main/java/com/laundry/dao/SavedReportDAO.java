package com.laundry.dao;

import com.laundry.model.SavedReport;
import com.laundry.util.DatabaseUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SavedReportDAO {
    public List<SavedReport> list(String search) throws SQLException {
        List<SavedReport> reports = new ArrayList<>();
        String q = search == null ? "" : search.trim();
        String sql = "SELECT * FROM saved_reports WHERE (?='' OR title LIKE ?) ORDER BY updated_at DESC";
        try (Connection c = DatabaseUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, q); ps.setString(2, "%" + q + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) reports.add(map(rs));
            }
        }
        return reports;
    }

    public SavedReport find(long id) throws SQLException {
        String sql = "SELECT * FROM saved_reports WHERE report_id=?";
        try (Connection c = DatabaseUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Saved report not found.");
                return map(rs);
            }
        }
    }

    public void save(SavedReport report) throws SQLException {
        if (report.getId() == 0) {
            String sql = "INSERT INTO saved_reports(title,from_date,to_date,order_status,notes) VALUES(?,?,?,?,?)";
            try (Connection c = DatabaseUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bind(ps, report); ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) { if (keys.next()) report.setId(keys.getLong(1)); }
            }
        } else {
            String sql = "UPDATE saved_reports SET title=?,from_date=?,to_date=?,order_status=?,notes=?,updated_at=CURRENT_TIMESTAMP WHERE report_id=?";
            try (Connection c = DatabaseUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                bind(ps, report); ps.setLong(6, report.getId());
                if (ps.executeUpdate() == 0) throw new IllegalArgumentException("Saved report not found.");
            }
        }
    }

    public void delete(long id) throws SQLException {
        String sql = "DELETE FROM saved_reports WHERE report_id=?";
        try (Connection c = DatabaseUtil.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0) throw new IllegalArgumentException("Saved report not found.");
        }
    }

    private void bind(PreparedStatement ps, SavedReport r) throws SQLException {
        ps.setString(1, r.getTitle());
        ps.setObject(2, r.getFromDate());
        ps.setObject(3, r.getToDate());
        ps.setString(4, r.getOrderStatus() == null ? "" : r.getOrderStatus());
        ps.setString(5, r.getNotes());
    }

    private SavedReport map(ResultSet rs) throws SQLException {
        SavedReport r = new SavedReport();
        r.setId(rs.getLong("report_id"));
        r.setTitle(rs.getString("title"));
        r.setFromDate(rs.getDate("from_date").toLocalDate());
        r.setToDate(rs.getDate("to_date").toLocalDate());
        r.setOrderStatus(rs.getString("order_status"));
        r.setNotes(rs.getString("notes"));
        r.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return r;
    }
}
