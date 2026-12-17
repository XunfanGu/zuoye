package com.clinic.servlet;

import com.clinic.dao.DeptDao;
import com.clinic.dao.RegisterDao;
import com.clinic.service.KioskIdentityService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;

/**
 * 自助终端：设备登录后，支持身份证、医保卡、电子凭证三种介质查询与静默建档挂号。
 */
@WebServlet(urlPatterns = {"/kiosk/query", "/kiosk/enroll", "/kiosk/register"})
public class KioskServlet extends HttpServlet {

    private final KioskIdentityService identityService = new KioskIdentityService();
    private final DeptDao deptDao = new DeptDao();
    private final RegisterDao registerDao = new RegisterDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/kiosk/index.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("/kiosk/query".equals(req.getServletPath())) {
            query(req, resp);
        } else if ("/kiosk/enroll".equals(req.getServletPath())) {
            enroll(req, resp);
        } else {
            register(req, resp);
        }
    }

    private void query(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String credential = credential(req);
        if (credential.isEmpty()) {
            redirectIndex(req, resp, "请输入身份证号、医保卡号或电子凭证码", "error");
            return;
        }
        try {
            String idCard = identityService.resolveIdCard(credential);
            if (idCard == null) {
                redirectIndex(req, resp, "未识别到有效身份信息，请核对后重试或前往人工窗口", "error");
                return;
            }
            KioskIdentityService.Identity identity = identityService.prepare(idCard);
            if (!identity.isRegistered()) {
                showProfile(req, resp, identity, idCard);
                return;
            }
            HttpSession session = req.getSession(true);
            session.setAttribute("kioskPatientId", identity.getPatient().getId());
            req.setAttribute("patient", identity.getPatient());
            req.setAttribute("insurance", identity.getInsurance());
            req.setAttribute("autoCreated", identity.isAutoCreated());
            req.setAttribute("deptList", deptDao.findActive());
            req.setAttribute("today", java.time.LocalDate.now().toString());
            req.getRequestDispatcher("/WEB-INF/views/kiosk/register.jsp").forward(req, resp);
        } catch (Exception e) {
            e.printStackTrace();
            redirectIndex(req, resp, "身份核验失败，请稍后重试或前往人工窗口", "error");
        }
    }

    /**
     * 未建档患者：展示系统识别出的身份与参保信息，由患者补充手机号后完成建档
     */
    private void enroll(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String credential = credential(req);
        String phone = trim(req.getParameter("phone"));
        try {
            String idCard = identityService.resolveIdCard(credential);
            if (idCard == null) {
                redirectIndex(req, resp, "身份信息已失效，请重新查询", "error");
                return;
            }
            if (!phone.matches("1[3-9]\\d{9}")) {
                KioskIdentityService.Identity identity = identityService.prepare(idCard);
                req.setAttribute("error", "请输入正确的 11 位手机号码");
                showProfile(req, resp, identity, idCard);
                return;
            }
            KioskIdentityService.Identity identity = identityService.complete(idCard, phone);
            HttpSession session = req.getSession(true);
            session.setAttribute("kioskPatientId", identity.getPatient().getId());
            req.setAttribute("patient", identity.getPatient());
            req.setAttribute("insurance", identity.getInsurance());
            req.setAttribute("autoCreated", identity.isAutoCreated());
            req.setAttribute("deptList", deptDao.findActive());
            req.setAttribute("today", java.time.LocalDate.now().toString());
            req.getRequestDispatcher("/WEB-INF/views/kiosk/register.jsp").forward(req, resp);
        } catch (Exception e) {
            e.printStackTrace();
            redirectIndex(req, resp, "建档失败，请稍后重试或前往人工窗口", "error");
        }
    }

    private void showProfile(HttpServletRequest req, HttpServletResponse resp,
                             KioskIdentityService.Identity identity, String idCard)
            throws ServletException, IOException {
        req.setAttribute("draft", identity.getPatient());
        req.setAttribute("insurance", identity.getInsurance());
        req.setAttribute("idCard", idCard);
        req.getRequestDispatcher("/WEB-INF/views/kiosk/profile.jsp").forward(req, resp);
    }

    private void register(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        Integer patientId = session == null ? null : (Integer) session.getAttribute("kioskPatientId");
        if (patientId == null) {
            redirectIndex(req, resp, "请先查询身份信息", "error");
            return;
        }
        int scheduleId = parseInt(req.getParameter("scheduleId"), -1);
        if (scheduleId <= 0) {
            redirectIndex(req, resp, "请选择要挂号的号源", "error");
            return;
        }
        RegisterDao.Result result = registerDao.create(patientId, scheduleId, "kiosk");
        if (result.isSuccess()) {
            resp.sendRedirect(req.getContextPath() + "/receipt?regId=" + result.getRegId() + "&from=kiosk");
        } else {
            redirectIndex(req, resp, result.getMessage(), "error");
        }
    }

    private String credential(HttpServletRequest req) {
        String value = trim(req.getParameter("credential"));
        if (value.isEmpty()) {
            value = trim(req.getParameter("idCard"));
        }
        return value.toUpperCase();
    }

    private void redirectIndex(HttpServletRequest req, HttpServletResponse resp, String msg, String type)
            throws IOException {
        resp.sendRedirect(req.getContextPath() + "/kiosk/index.jsp?msg="
                + URLEncoder.encode(msg, "UTF-8") + "&type=" + type);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return defaultValue;
        }
    }
}
