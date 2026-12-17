package com.clinic.filter;

import com.clinic.model.User;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;

/**
 * 登录与 RBAC 权限过滤器：
 * 1. 未登录访问后台地址 -> 跳转登录页
 * 2. 按账号角色放行：管理员 /admin/*、医生 /doctor/*、收费员 /window/*
 * 3. 医保对账归属管理端，收费员无权访问
 */
@WebFilter(urlPatterns = {"/window/*", "/admin/*", "/doctor/*",
        "/patient/*", "/register/*", "/api/*"})
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        // 登录页放行
        if ("/window/login.jsp".equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (user == null) {
            // 自助终端与手机端选号使用只读字典接口，无需登录；患者信息查询仍需登录
            if ("/api/depts".equals(path) || "/api/doctors".equals(path)
                    || "/api/schedules".equals(path)) {
                chain.doFilter(request, response);
                return;
            }
            resp.sendRedirect(req.getContextPath() + "/window/login.jsp?msg="
                    + URLEncoder.encode("请先登录", "UTF-8"));
            return;
        }

        String role = user.getRole();
        String roleText = user.getRoleText();

        boolean allowed;
        if (path.startsWith("/admin/")) {
            allowed = "admin".equals(role);
        } else if (path.startsWith("/doctor/")) {
            allowed = "doctor".equals(role);
        } else if (path.startsWith("/window/")) {
            // 收费员专属：管理员不兼职窗口收费业务
            allowed = "window".equals(role);
        } else if (path.startsWith("/patient/") || path.startsWith("/register/")
                || "/api/patient".equals(path)) {
            // 建档、窗口挂号与患者查询仅限收费员
            allowed = "window".equals(role);
        } else {
            allowed = true;
        }

        if (!allowed) {
            req.setAttribute("msg", "当前身份【" + roleText + "】无权访问该页面");
            req.getRequestDispatcher("/WEB-INF/views/403.jsp").forward(req, resp);
            return;
        }
        // 登录后页面禁止缓存，退出后浏览器回退不会显示旧工作台
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);
        chain.doFilter(request, response);
    }
}
