package com.clinic.servlet;

import com.clinic.dao.RegisterDao;
import com.clinic.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;

/**
 * 窗口挂号与退号退费
 */
@WebServlet(urlPatterns = {"/register/create", "/register/return"})
public class RegisterServlet extends HttpServlet {

    private final RegisterDao registerDao = new RegisterDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (user == null || (!"window".equals(user.getRole()) && !"admin".equals(user.getRole()))) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        if ("/register/create".equals(req.getServletPath())) {
            create(req, resp);
        } else {
            refund(req, resp);
        }
    }

    private void create(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = loginUser(req);
        int patientId = parseInt(req.getParameter("patientId"), -1);
        int scheduleId = parseInt(req.getParameter("scheduleId"), -1);
        boolean overQuota = "1".equals(req.getParameter("overQuota"));
        String reason = trim(req.getParameter("overReason"));

        if (patientId <= 0) {
            redirect(resp, req, "请先查询患者档案", "error");
            return;
        }
        if (scheduleId <= 0) {
            redirect(resp, req, "请选择排班号源", "error");
            return;
        }
        if (overQuota && user != null && !"window".equals(user.getRole())) {
            redirect(resp, req, "当前身份无窗口强制加号权限", "error");
            return;
        }

        RegisterDao.Result result = registerDao.create(patientId, scheduleId, "window",
                overQuota, user == null ? "系统" : user.getRealName(), reason);
        if (result.isSuccess()) {
            resp.sendRedirect(req.getContextPath() + "/receipt?regId=" + result.getRegId() + "&from=window");
        } else {
            redirect(resp, req, result.getMessage(), "error");
        }
    }

    private void refund(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = loginUser(req);
        int regId = parseInt(req.getParameter("regId"), -1);
        String reason = trim(req.getParameter("reason"));
        if (regId <= 0) {
            resp.sendRedirect(req.getContextPath() + "/window/registers?msg="
                    + URLEncoder.encode("退号参数错误", "UTF-8") + "&type=error");
            return;
        }
        if (reason.isEmpty()) {
            resp.sendRedirect(req.getContextPath() + "/window/register/detail?regId=" + regId
                    + "&msg=" + URLEncoder.encode("请填写退号原因", "UTF-8") + "&type=error");
            return;
        }
        RegisterDao.Result result = registerDao.refund(regId, reason,
                user == null ? "系统" : user.getRealName(), "window");
        resp.sendRedirect(req.getContextPath() + "/window/register/detail?regId=" + regId
                + "&msg=" + URLEncoder.encode(result.getMessage(), "UTF-8")
                + "&type=" + (result.isSuccess() ? "success" : "error"));
    }

    private User loginUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private void redirect(HttpServletResponse resp, HttpServletRequest req, String msg, String type)
            throws IOException {
        resp.sendRedirect(req.getContextPath() + "/window/register?msg="
                + URLEncoder.encode(msg, "UTF-8") + "&type=" + type);
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return defaultValue;
        }
    }
}
