package com.laundry.controller;

import com.laundry.model.SavedReport;
import com.laundry.service.SavedReportService;
import com.laundry.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;

@WebServlet("/reports/manage")
public class SavedReportServlet extends BaseServlet {
    private final SavedReportService service = new SavedReportService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            String action = request.getParameter("action");
            if ("new".equals(action) || "edit".equals(action)) { form(request, response); return; }
            request.setAttribute("reports", service.list(request.getParameter("q")));
            view(request, response, "report/list");
        } catch (Exception e) { failure(request, response, e, "/reports"); }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            String action = request.getParameter("action");
            if ("save".equals(action)) {
                SavedReport r = new SavedReport();
                String id = request.getParameter("id");
                if (id != null && !id.isBlank()) r.setId(Long.parseLong(id));
                r.setTitle(request.getParameter("title"));
                r.setFromDate(LocalDate.parse(request.getParameter("fromDate")));
                r.setToDate(LocalDate.parse(request.getParameter("toDate")));
                r.setOrderStatus(request.getParameter("orderStatus"));
                r.setNotes(request.getParameter("notes"));
                service.save(r);
                WebUtil.flash(request, "success", "Report saved successfully.");
            } else if ("delete".equals(action)) {
                service.delete(WebUtil.longParameter(request, "id"));
                WebUtil.flash(request, "success", "Saved report deleted.");
            } else throw new IllegalArgumentException("Invalid report action.");
            redirect(request, response, "/reports/manage");
        } catch (Exception e) { failure(request, response, e, "/reports/manage"); }
    }

    private void form(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            SavedReport r;
            if ("edit".equals(request.getParameter("action"))) r = service.find(WebUtil.longParameter(request, "id"));
            else {
                r = new SavedReport();
                r.setFromDate(LocalDate.now().withDayOfMonth(1));
                r.setToDate(LocalDate.now());
                r.setOrderStatus("");
            }
            request.setAttribute("report", r);
            request.setAttribute("statuses", SavedReportService.STATUSES);
            view(request, response, "report/form");
        } catch (Exception e) { failure(request, response, e, "/reports/manage"); }
    }
}
