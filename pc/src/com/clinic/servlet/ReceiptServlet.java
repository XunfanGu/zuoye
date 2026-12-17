package com.clinic.servlet;

import com.clinic.dao.RegisterDao;
import com.clinic.model.RegisterView;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;

/**
 * 挂号凭条：挂号费统一按现金收取，诊疗结算方式由接诊医生指定
 */
@WebServlet("/receipt")
public class ReceiptServlet extends HttpServlet {

    private final RegisterDao registerDao = new RegisterDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        int regId = parseInt(req.getParameter("regId"), -1);
        RegisterView reg = regId <= 0 ? null : registerDao.findById(regId);
        if (reg == null) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            req.setAttribute("msg", "挂号单不存在或已被删除");
            req.getRequestDispatcher("/WEB-INF/views/403.jsp").forward(req, resp);
            return;
        }

        BigDecimal fee = reg.getRegFee() == null ? BigDecimal.ZERO : reg.getRegFee();

        String from = req.getParameter("from");
        boolean kiosk = "kiosk".equals(from);
        boolean refundType = "refund".equals(req.getParameter("type"));

        req.setAttribute("reg", reg);
        req.setAttribute("fee", fee);
        req.setAttribute("fromKiosk", kiosk);
        req.setAttribute("refundType", refundType);

        String view;
        if (refundType) {
            view = "/WEB-INF/views/refund_receipt.jsp";
        } else {
            view = kiosk ? "/WEB-INF/views/kiosk/receipt.jsp" : "/WEB-INF/views/receipt.jsp";
        }
        req.getRequestDispatcher(view).forward(req, resp);
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return defaultValue;
        }
    }
}
