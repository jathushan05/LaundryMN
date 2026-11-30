package com.laundry.controller;

import com.laundry.service.InventoryService;
import com.laundry.service.OrderService;
import com.laundry.service.ReportService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/reports")
public class ReportServlet extends BaseServlet {
    private final ReportService reportService = new ReportService();
    private final OrderService orderService = new OrderService();
    private final InventoryService inventoryService = new InventoryService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            String from = request.getParameter("from");
            String to = request.getParameter("to");
            String status = request.getParameter("status");
            if (request.getParameter("id") != null) {
                com.laundry.model.SavedReport saved = new com.laundry.service.SavedReportService()
                        .find(com.laundry.util.WebUtil.longParameter(request, "id"));
                request.setAttribute("savedReport", saved);
                from = saved.getFromDate().toString(); to = saved.getToDate().toString(); status = saved.getOrderStatus();
            }
            try {
                if (from != null && !from.isBlank()) java.time.LocalDate.parse(from);
                if (to != null && !to.isBlank()) java.time.LocalDate.parse(to);
            } catch (java.time.format.DateTimeParseException e) {
                throw new IllegalArgumentException("Enter valid report dates.");
            }
            if (from != null && to != null && !from.isBlank() && !to.isBlank() && from.compareTo(to) > 0)
                throw new IllegalArgumentException("The end date must not precede the start date.");
            if (status != null && !status.isBlank() && !com.laundry.service.SavedReportService.STATUSES.contains(status))
                throw new IllegalArgumentException("Invalid order status.");
            request.setAttribute("rangeFrom", from); request.setAttribute("rangeTo", to); request.setAttribute("rangeStatus", status);
            com.laundry.model.DashboardStats stats = reportService.dashboard();
            request.setAttribute("stats", stats);
            request.setAttribute("orders", orderService.list("", status, from, to, null));
            com.laundry.model.FinancialSummary finance = reportService.financialSummary(from, to, status);
            request.setAttribute("finance", finance);
            boolean ranged = (from != null && !from.isBlank()) || (to != null && !to.isBlank());
            java.util.Map<String, java.math.BigDecimal> revenueChart = new java.util.LinkedHashMap<>();
            if (ranged) finance.getMonthly().forEach(line -> revenueChart.put(line.getMonth(), line.getCredit()));
            else revenueChart.putAll(stats.getMonthlyRevenueChart());
            request.setAttribute("revenueChart", revenueChart);
            request.setAttribute("popularServices", reportService.popularServices(from, to));
            request.setAttribute("inventoryUsage", reportService.inventoryUsage(from, to));
            request.setAttribute("deliveryPerformance", reportService.deliveryPerformance(from, to));
            request.setAttribute("lowStock", inventoryService.list("", "", "ACTIVE", true));
            view(request, response, "report/dashboard");
        } catch (Exception e) {
            failure(request, response, e, "/dashboard");
        }
    }
}
