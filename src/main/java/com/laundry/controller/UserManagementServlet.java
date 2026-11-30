package com.laundry.controller;

import com.laundry.model.Role;
import com.laundry.model.User;
import com.laundry.service.UserManagementService;
import com.laundry.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;

@WebServlet("/users/*")
public class UserManagementServlet extends BaseServlet {
    private final UserManagementService service = new UserManagementService();
    private String text(HttpServletRequest r,String key) { String value=r.getParameter(key); return value==null?"":value.trim(); }
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse s) throws ServletException,IOException {
        if (!hasRole(r,"ADMINISTRATOR")) { s.sendError(403); return; }
        r.setAttribute("pageTitle","Users"); r.setAttribute("roles",Role.values());
        try {
            String path=WebUtil.path(r);
            if ("/edit".equals(path) || "/new".equals(path)) {
                User u = "/new".equals(path) ? new User() : service.get(WebUtil.longParameter(r,"id"));
                if (u.getId()==null) { u.setRole(Role.RECEPTIONIST); u.setStatus("ACTIVE"); }
                r.setAttribute("account",u); view(r,s,"user/form");
            } else if ("/".equals(path)) {
                r.setAttribute("users",service.list(text(r,"search"),text(r,"role"),text(r,"status")));
                view(r,s,"user/list");
            } else s.sendError(404);
        } catch (Exception e) { failure(r,s,e,"/dashboard"); }
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse s) throws IOException {
        if (!hasRole(r,"ADMINISTRATOR")) { s.sendError(403); return; }
        try {
            long actor=((Number)r.getSession().getAttribute("userId")).longValue();
            String path=WebUtil.path(r);
            if ("/password".equals(path)) {
                service.reset(actor,WebUtil.longParameter(r,"id"),r.getParameter("password"),r.getParameter("confirmPassword"));
                WebUtil.flash(r,"success","Password changed. The user must sign in again with the new password.");
            } else if ("/save".equals(path)) {
                User u=new User(); if (!text(r,"id").isEmpty()) u.setId(WebUtil.longParameter(r,"id"));
                u.setFullName(text(r,"fullName")); u.setEmail(text(r,"email").toLowerCase(Locale.ROOT));
                u.setRole(Role.valueOf(text(r,"role"))); u.setStatus(text(r,"status"));
                service.save(actor,u,r.getParameter("password"),r.getParameter("confirmPassword"));
                WebUtil.flash(r,"success","Account saved successfully.");
            } else if ("/delete".equals(path)) {
                service.delete(actor,WebUtil.longParameter(r,"id"));
                WebUtil.flash(r,"success","Account permanently deleted.");
            } else { s.sendError(404); return; }
            redirect(r,s,"/users/");
        } catch (Exception e) { failure(r,s,e,"/users/"); }
    }
}
