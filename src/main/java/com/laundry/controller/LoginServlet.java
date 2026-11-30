package com.laundry.controller;

import com.laundry.model.User;
import com.laundry.service.AuthService;
import com.laundry.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

@WebServlet("/login")
public class LoginServlet extends BaseServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);
        moveRegistrationAndFlashMessages(request);
        view(request, response, "auth/login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        email = email == null ? "" : email.trim().toLowerCase();
        request.setAttribute("email", email);
        try {
            Optional<User> result = authService.authenticate(email, password);
            if (result.isEmpty()) {
                request.setAttribute("error", "Invalid email or password, or the account is inactive.");
                view(request, response, "auth/login");
                return;
            }
            User user = result.get();
            HttpSession session = request.getSession(true);
            request.changeSessionId();
            session.setAttribute("userId", user.getId());
            session.setAttribute("credentialSnapshot", user.getPasswordHash());
            session.setAttribute("userName", user.getFullName());
            session.setAttribute("userEmail", user.getEmail());
            session.setAttribute("role", user.getRole().name());
            session.setAttribute("roleLabel", user.getRole().getLabel());
            session.setAttribute("customerId", user.getCustomerId());
            WebUtil.flash(request, "success", "Signed in successfully. Welcome back, " + user.getFullName() + ".");
            Object trackingOrder = session.getAttribute("pendingTrackingOrder");
            session.removeAttribute("pendingTrackingOrder");
            if (trackingOrder instanceof String order && order.matches("[A-Za-z0-9-]{1,50}")
                    && hasRole(request, "CUSTOMER", "ADMINISTRATOR", "RECEPTIONIST", "LAUNDRY_STAFF")) {
                redirect(request, response, "/orders/?search=" + java.net.URLEncoder.encode(order, java.nio.charset.StandardCharsets.UTF_8));
                return;
            }
            redirect(request, response, "/dashboard");
        } catch (SQLException e) {
            getServletContext().log("Sign in database operation failed for " + email, e);
            request.setAttribute("error", "Cannot connect to the database. Check database.properties and make sure MySQL is running.");
            view(request, response, "auth/login");
        } catch (IllegalArgumentException e) {
            getServletContext().log("Stored password data is invalid for " + email, e);
            request.setAttribute("error", "This account cannot be verified. Please contact an administrator.");
            view(request, response, "auth/login");
        }
    }

    private void moveRegistrationAndFlashMessages(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return;

        Object registeredEmail = session.getAttribute("registeredEmail");
        if (registeredEmail != null) {
            request.setAttribute("email", registeredEmail.toString());
            session.removeAttribute("registeredEmail");
        }

        Object flashMessage = session.getAttribute("flashMessage");
        if (flashMessage != null) {
            request.setAttribute("flashMessage", flashMessage.toString());
            Object flashType = session.getAttribute("flashType");
            request.setAttribute("flashType", flashType == null ? "info" : flashType.toString());
            session.removeAttribute("flashMessage");
            session.removeAttribute("flashType");
        }
    }
}
