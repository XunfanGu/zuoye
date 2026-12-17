package com.clinic.servlet;

import com.clinic.dao.RealtimeDao;
import com.clinic.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 实时数据版本接口：前端定时轮询，版本变化时刷新页面。
 */
@WebServlet("/realtime/version")
public class RealtimeServlet extends HttpServlet {

    private final RealtimeDao realtimeDao = new RealtimeDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String scope = req.getParameter("scope");
        if (scope == null || scope.isEmpty()) {
            scope = "window";
        }
        Integer doctorId = null;
        if ("doctor".equals(scope)) {
            User user = (User) req.getSession().getAttribute("loginUser");
            if (user == null || user.getDoctorId() == null) {
                writeVersion(resp, "");
                return;
            }
            doctorId = user.getDoctorId();
        }
        writeVersion(resp, realtimeDao.version(scope, doctorId));
    }

    private void writeVersion(HttpServletResponse resp, String version) throws IOException {
        String safe = version == null ? "" : version.replace("\\", "").replace("\"", "");
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write("{\"version\":\"" + safe + "\"}");
    }
}
