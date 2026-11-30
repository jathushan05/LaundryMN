package com.laundry.controller;

import com.laundry.dao.UserDAO;
import com.laundry.dao.CustomerDAO;
import com.laundry.model.Customer;
import com.laundry.model.PickupDelivery;
import com.laundry.model.Role;
import com.laundry.service.DeliveryService;
import com.laundry.service.OrderService;
import com.laundry.util.ValidationUtil;
import com.laundry.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;

@WebServlet("/deliveries/*")
public class DeliveryServlet extends BaseServlet {
    private final DeliveryService deliveryService = new DeliveryService();
    private final OrderService orderService = new OrderService();
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String path = WebUtil.path(request);
        Long customerId = hasRole(request, "CUSTOMER") ? WebUtil.currentCustomerId(request) : null;
        try {
            if ("/request".equals(path)) {
                requireCustomer(request);
                long currentCustomerId = WebUtil.currentCustomerId(request);
                request.setAttribute("customer", new CustomerDAO().findById(currentCustomerId).orElseThrow(() -> new IllegalArgumentException("Customer profile not found.")));
                request.setAttribute("orders", deliveryService.availableOrders(currentCustomerId));
                view(request, response, "delivery/request");
            } else if ("/edit".equals(path)) {
                requireManager(request);
                prepareForm(request, deliveryService.get(WebUtil.longParameter(request, "id"), null));
                view(request, response, "delivery/form");
            } else if ("/view".equals(path)) {
                request.setAttribute("delivery", deliveryService.get(WebUtil.longParameter(request, "id"), customerId));
                view(request, response, "delivery/view");
            } else {
                request.setAttribute("deliveries", deliveryService.list(request.getParameter("status"), request.getParameter("date"), customerId));
                view(request, response, "delivery/list");
            }
        } catch (SecurityException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (Exception e) {
            failure(request, response, e, "/dashboard");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            String action = request.getParameter("action");
            if ("customerRequest".equals(action)) {
                requireCustomer(request);
                PickupDelivery delivery = readCustomerRequest(request);
                long customerId = WebUtil.currentCustomerId(request);
                long userId = (Long) request.getSession().getAttribute("userId");
                deliveryService.createCustomerRequest(delivery, customerId, userId);
                WebUtil.flash(request, "success", "Delivery request submitted. The delivery coordinator will schedule it.");
                redirect(request, response, "/deliveries/");
                return;
            }
            if ("updateAddress".equals(action)) {
                long id = WebUtil.longParameter(request, "id");
                Long customerId = hasRole(request, "CUSTOMER") ? WebUtil.currentCustomerId(request) : null;
                PickupDelivery delivery = deliveryService.get(id, customerId);
                String pickup = request.getParameter("pickupAddress");
                String deliveryAddr = request.getParameter("deliveryAddress");
                new com.laundry.dao.DeliveryDAO().updateAddresses(delivery.getId(), pickup, deliveryAddr);
                orderService.updateAddress(delivery.getOrderId(), pickup, deliveryAddr, "DELIVERY", customerId);
                WebUtil.flash(request, "success", "Pickup & Delivery address updated successfully.");
                redirect(request, response, "/deliveries/view?id=" + id);
                return;
            }
            requireManager(request);
            if ("update".equals(action)) {
                deliveryService.update(readDelivery(request, true));
                WebUtil.flash(request, "success", "Pickup and delivery request updated.");
            } else if ("status".equals(action)) {
                deliveryService.updateStatus(WebUtil.longParameter(request, "id"), request.getParameter("status"));
                WebUtil.flash(request, "success", "Delivery status updated.");
            } else if ("delete".equals(action)) {
                deliveryService.delete(WebUtil.longParameter(request, "id"));
                WebUtil.flash(request, "success", "Pickup and delivery request permanently deleted.");
            } else throw new IllegalArgumentException("Invalid delivery action.");
            redirect(request, response, "/deliveries/");
        } catch (SecurityException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (Exception e) {
            failure(request, response, e, "/deliveries/");
        }
    }

    private void prepareForm(HttpServletRequest request, PickupDelivery delivery) throws Exception {
        request.setAttribute("delivery", delivery);
        request.setAttribute("orders", orderService.list("", "", "", "", null));
        request.setAttribute("coordinators", userDAO.findActiveByRole(Role.DELIVERY_COORDINATOR));
    }

    private PickupDelivery readCustomerRequest(HttpServletRequest request) {
        PickupDelivery delivery = new PickupDelivery();
        delivery.setOrderId(WebUtil.longParameter(request, "orderId"));
        delivery.setPickupAddress(request.getParameter("pickupAddress"));
        delivery.setDeliveryAddress(request.getParameter("deliveryAddress"));
        delivery.setNotes(request.getParameter("notes"));
        return delivery;
    }

    private void requireCustomer(HttpServletRequest request) {
        if (!hasRole(request, "CUSTOMER")) throw new SecurityException("Only customers can request delivery.");
    }

    private PickupDelivery readDelivery(HttpServletRequest request, boolean update) {
        PickupDelivery delivery = new PickupDelivery();
        if (update) delivery.setId(WebUtil.longParameter(request, "id"));
        delivery.setOrderId(WebUtil.longParameter(request, "orderId"));
        delivery.setPickupAt(parseDateTime(request.getParameter("pickupAt")));
        delivery.setDeliveryAt(parseDateTime(request.getParameter("deliveryAt")));
        delivery.setPickupAddress(request.getParameter("pickupAddress"));
        delivery.setDeliveryAddress(request.getParameter("deliveryAddress"));
        String coordinator = request.getParameter("coordinatorId");
        delivery.setCoordinatorId(ValidationUtil.blank(coordinator) ? null : Long.parseLong(coordinator));
        delivery.setStatus(request.getParameter("status"));
        delivery.setNotes(request.getParameter("notes"));
        return delivery;
    }

    private LocalDateTime parseDateTime(String value) { return ValidationUtil.blank(value) ? null : LocalDateTime.parse(value); }

    private void requireManager(HttpServletRequest request) {
        if (!hasRole(request, "ADMINISTRATOR", "DELIVERY_COORDINATOR")) throw new SecurityException("Access denied.");
    }
}
