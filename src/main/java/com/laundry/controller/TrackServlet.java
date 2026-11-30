package com.laundry.controller;

import com.laundry.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@WebServlet("/track")
public class TrackServlet extends BaseServlet {
    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String order = request.getParameter("order");
        if (order == null || !order.matches("[A-Za-z0-9-]{1,50}")) {
            WebUtil.flash(request, "danger", "Enter a valid order number using letters, numbers and hyphens.");
            redirect(request, response, "/home#tracking"); return;
        }
        if (request.getSession().getAttribute("userId") == null) {
            request.getSession().setAttribute("pendingTrackingOrder", order);
            WebUtil.flash(request, "info", "Please sign in to securely track your order.");
            redirect(request, response, "/login"); return;
        }
        if (!hasRole(request, "CUSTOMER", "ADMINISTRATOR", "RECEPTIONIST", "LAUNDRY_STAFF")) {
            response.sendError(403); return;
        }
        redirect(request, response, "/orders/?search=" + URLEncoder.encode(order, StandardCharsets.UTF_8));
    }
}
