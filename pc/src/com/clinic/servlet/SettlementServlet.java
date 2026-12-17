package com.clinic.servlet;

import com.clinic.dao.RegisterDao;
import com.clinic.dao.SettlementDao;
import com.clinic.model.InsuranceTrade;
import com.clinic.model.RegisterView;
import com.clinic.model.Settlement;
import com.clinic.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.util.Collections;

/**
 * 诊疗结算台：医保按“人员核验 -> 预结算 -> 正式结算 -> 退费冲正”办理，自费直接收取。
 */
@WebServlet(urlPatterns = {"/settle", "/settle/confirm", "/settle/result",
        "/settle/pre", "/settle/pay", "/settle/refund"})
public class SettlementServlet extends HttpServlet {

    private final RegisterDao registerDao = new RegisterDao();
    private final SettlementDao settlementDao = new SettlementDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (requireUser(req, resp) == null) {
            return;
        }
        int regId = parseInt(req.getParameter("regId"), -1);
        RegisterView reg = regId <= 0 ? null : registerDao.findById(regId);
        if (reg == null) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            req.setAttribute("msg", "挂号单不存在，无法结算");
            req.getRequestDispatcher("/WEB-INF/views/403.jsp").forward(req, resp);
            return;
        }
        Settlement settlement = settlementDao.findByRegId(regId);
        InsuranceTrade trade = settlementDao.findTradeByRegId(regId);
        req.setAttribute("reg", reg);
        req.setAttribute("settlement", settlement);
        req.setAttribute("trade", trade);
        req.setAttribute("details", trade == null
                ? Collections.emptyList() : settlementDao.findDetailsByTradeId(trade.getId()));

        if (settlement == null && reg.getStatus() == 2 && reg.getTreatFee() != null
                && "cash".equals(reg.getSettleType())) {
            BigDecimal self = reg.getTreatFee().setScale(2, RoundingMode.HALF_UP);
            req.setAttribute("previewMedical", false);
            req.setAttribute("previewSelf", self);
        }

        String path = req.getServletPath();
        if ("/settle/confirm".equals(path)) {
            if (settlement != null) {
                resp.sendRedirect(req.getContextPath() + "/settle/result?regId=" + regId);
                return;
            }
            req.getRequestDispatcher("/WEB-INF/views/settle_confirm.jsp").forward(req, resp);
            return;
        }
        if ("/settle/result".equals(path)) {
            if (settlement == null) {
                resp.sendRedirect(req.getContextPath() + "/settle?regId=" + regId);
                return;
            }
            req.getRequestDispatcher("/WEB-INF/views/settle_result.jsp").forward(req, resp);
            return;
        }
        req.getRequestDispatcher("/WEB-INF/views/settle.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = requireUser(req, resp);
        if (user == null) {
            return;
        }
        int regId = parseInt(req.getParameter("regId"), -1);
        if (regId <= 0) {
            resp.sendRedirect(req.getContextPath() + "/window/settlements");
            return;
        }
        String path = req.getServletPath();
        if ("/settle/refund".equals(path) && !"window".equals(user.getRole())) {
            resp.sendRedirect(req.getContextPath() + "/settle?regId=" + regId
                    + "&msg=" + URLEncoder.encode("退费冲正仅限收费员办理", "UTF-8")
                    + "&type=error");
            return;
        }
        SettlementDao.Result result;
        String target;
        if ("/settle/pre".equals(path)) {
            result = settlementDao.preSettle(regId, user.getRealName());
            target = result.isSuccess() ? "/settle/confirm" : "/settle";
        } else if ("/settle/refund".equals(path)) {
            result = settlementDao.refund(regId, user.getRealName());
            target = "/settle/result";
        } else {
            result = settlementDao.settle(regId, user.getRealName());
            target = result.isSuccess() ? "/settle/result" : "/settle";
        }
        resp.sendRedirect(req.getContextPath() + target + "?regId=" + regId
                + "&msg=" + URLEncoder.encode(result.getMessage(), "UTF-8")
                + "&type=" + (result.isSuccess() ? "success" : "error"));
    }

    private User requireUser(HttpServletRequest req, HttpServletResponse resp)
            throws IOException, ServletException {
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/window/login.jsp?msg="
                    + URLEncoder.encode("请先登录", "UTF-8"));
            return null;
        }
        if ("admin".equals(user.getRole())) {
            req.setAttribute("msg", "管理员账号不参与收费结算，请使用收费员账号办理");
            req.getRequestDispatcher("/WEB-INF/views/403.jsp").forward(req, resp);
            return null;
        }
        return user;
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return defaultValue;
        }
    }
}
