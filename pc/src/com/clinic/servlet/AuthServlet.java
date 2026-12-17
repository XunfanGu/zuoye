package com.clinic.servlet;

import com.clinic.dao.UserDao;
import com.clinic.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;

/**
 * 登录 / 退出
 */
@WebServlet(urlPatterns = {"/login", "/logout"})
public class AuthServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("/logout".equals(req.getServletPath())) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            resp.setHeader("Pragma", "no-cache");
            resp.setDateHeader("Expires", 0);
            resp.sendRedirect(req.getContextPath() + "/window/login.jsp?msg="
                    + URLEncoder.encode("已退出登录，请重新登录", "UTF-8"));
            return;
        }
        resp.sendRedirect(req.getContextPath() + "/window/login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String username = trim(req.getParameter("username"));
        String password = trim(req.getParameter("password"));

        if (username.isEmpty() || password.isEmpty()) {
            req.setAttribute("error", "请输入账号和密码");
            req.getRequestDispatcher("/window/login.jsp").forward(req, resp);
            return;
        }

        User user = userDao.login(username, password);
        if (user == null) {
            req.setAttribute("error", "账号或密码错误，请重新输入");
            req.setAttribute("lastUsername", username);
            req.getRequestDispatcher("/window/login.jsp").forward(req, resp);
            return;
        }

        req.getSession(true);
        req.changeSessionId();
        req.getSession().setAttribute("loginUser", user);
        resp.sendRedirect(req.getContextPath() + homeOf(user.getRole()));
    }

    private String homeOf(String role) {
        if ("admin".equals(role)) {
            return "/admin/index";
        }
        if ("doctor".equals(role)) {
            return "/doctor/index";
        }
        return "/window/index";
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
