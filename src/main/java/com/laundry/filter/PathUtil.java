package com.laundry.filter;

import jakarta.servlet.http.HttpServletRequest;

final class PathUtil {
    private PathUtil() { }

    static String applicationPath(HttpServletRequest request) {
        String context = request.getContextPath();
        String uri = request.getRequestURI();
        String path = uri.substring(context.length());
        int query = path.indexOf(';');
        if (query >= 0) path = path.substring(0, query);
        if (path.isEmpty()) return "/";
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }
}
