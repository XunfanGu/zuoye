package com.clinic.servlet;

import com.clinic.dao.DiseaseDao;
import com.clinic.dao.DoctorDao;
import com.clinic.dao.RegisterDao;
import com.clinic.dao.SettlementDao;
import com.clinic.model.Doctor;
import com.clinic.model.RegisterView;
import com.clinic.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * 医生工作台：叫号 -> 独立接诊台页登记病种/诊断/结算方式 -> 医保或自费结算
 */
@WebServlet(urlPatterns = {"/doctor/index", "/doctor/records", "/doctor/consult",
        "/doctor/call", "/doctor/cancel", "/doctor/visit"})
public class DoctorServlet extends HttpServlet {

    private final RegisterDao registerDao = new RegisterDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final DiseaseDao diseaseDao = new DiseaseDao();
    private final SettlementDao settlementDao = new SettlementDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = loginUser(req);
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/window/login.jsp?msg="
                    + URLEncoder.encode("请先登录", "UTF-8"));
            return;
        }
        if (user.getDoctorId() == null) {
            req.setAttribute("msg", "当前医生账号未关联医生档案");
            req.getRequestDispatcher("/WEB-INF/views/403.jsp").forward(req, resp);
            return;
        }
        if ("/doctor/consult".equals(req.getServletPath())) {
            showConsult(req, resp, user);
        } else if ("/doctor/records".equals(req.getServletPath())) {
            showRecords(req, resp, user);
        } else if ("/doctor/index".equals(req.getServletPath())) {
            showWorkbench(req, resp, user);
        } else {
            resp.sendRedirect(req.getContextPath() + "/doctor/index");
        }
    }

    private void showRecords(HttpServletRequest req, HttpServletResponse resp, User user)
            throws ServletException, IOException {
        List<RegisterView> recordList = new ArrayList<>();
        for (RegisterView item : registerDao.findByDoctorToday(user.getDoctorId())) {
            if (item.getStatus() != 1 && item.getStatus() != 4) {
                recordList.add(item);
            }
        }
        req.setAttribute("doctor", doctorDao.findById(user.getDoctorId()));
        req.setAttribute("recordList", recordList);
        req.getRequestDispatcher("/WEB-INF/views/doctor/records.jsp").forward(req, resp);
    }

    private void showWorkbench(HttpServletRequest req, HttpServletResponse resp, User user)
            throws ServletException, IOException {
        List<RegisterView> list = registerDao.findByDoctorToday(user.getDoctorId());
        List<RegisterView> waitingList = new ArrayList<>();
        List<RegisterView> recordList = new ArrayList<>();
        RegisterView current = null;
        int visited = 0;
        int pendingSettle = 0;
        for (RegisterView item : list) {
            if (item.getStatus() == 1) {
                waitingList.add(item);
            } else if (item.getStatus() == 4) {
                current = item;
            } else {
                recordList.add(item);
                if (item.getStatus() == 2) {
                    visited++;
                    if (item.getSettleStatus() == 0) {
                        pendingSettle++;
                    }
                }
            }
        }
        Doctor doctor = doctorDao.findById(user.getDoctorId());
        req.setAttribute("doctor", doctor);
        req.setAttribute("current", current);
        req.setAttribute("waitingList", waitingList);
        req.setAttribute("recordList", recordList);
        req.setAttribute("waitingCount", waitingList.size());
        req.setAttribute("calledCount", current == null ? 0 : 1);
        req.setAttribute("visitedCount", visited);
        req.setAttribute("pendingSettle", pendingSettle);
        req.getRequestDispatcher("/WEB-INF/views/doctor/index.jsp").forward(req, resp);
    }

    private void showConsult(HttpServletRequest req, HttpServletResponse resp, User user)
            throws ServletException, IOException {
        int regId = parseInt(req.getParameter("regId"), -1);
        RegisterView reg = regId > 0
                ? registerDao.findByIdForDoctor(regId, user.getDoctorId())
                : null;
        if (reg == null && regId <= 0) {
            for (RegisterView item : registerDao.findByDoctorToday(user.getDoctorId())) {
                if (item.getStatus() == 4) {
                    reg = item;
                    break;
                }
            }
        }
        if (reg == null) {
            resp.sendRedirect(req.getContextPath() + "/doctor/index?msg="
                    + URLEncoder.encode("当前没有可接诊的患者，请先在候诊队列叫号", "UTF-8")
                    + "&type=error");
            return;
        }
        if (reg.getStatus() == 2 && "medical".equals(reg.getSettleType())) {
            // 医保患者接诊完成后不再展示接诊结果页，直接进入模拟医保结算系统
            resp.sendRedirect(req.getContextPath() + "/settle?regId=" + reg.getId());
            return;
        }
        Doctor doctor = doctorDao.findById(user.getDoctorId());
        req.setAttribute("doctor", doctor);
        req.setAttribute("reg", reg);
        req.setAttribute("diseaseList", doctor == null
                ? diseaseDao.findAllForConsult() : diseaseDao.findByDeptForConsult(doctor.getDeptId()));
        req.setAttribute("settlement", settlementDao.findByRegId(reg.getId()));
        req.getRequestDispatcher("/WEB-INF/views/doctor/consult.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = loginUser(req);
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/window/login.jsp?msg="
                    + URLEncoder.encode("请先登录", "UTF-8"));
            return;
        }
        String path = req.getServletPath();
        String msg;
        String type = "error";
        String target = "/doctor/index";
        if (user.getDoctorId() == null) {
            msg = "当前医生账号未关联医生档案";
        } else if ("/doctor/call".equals(path)) {
            int regId = parseInt(req.getParameter("regId"), -1);
            RegisterDao.Result result = regId > 0
                    ? registerDao.call(regId, user.getDoctorId())
                    : registerDao.callNext(user.getDoctorId());
            msg = result.getMessage();
            if (result.isSuccess()) {
                RegisterView reg = registerDao.findById(result.getRegId());
                if (reg != null) {
                    msg = "已叫号：请 " + reg.getPatientName() + "（" + reg.getPatientNo() + "）到诊室就诊";
                }
                type = "success";
                target = "/doctor/consult?regId=" + result.getRegId();
                resp.sendRedirect(req.getContextPath() + target
                        + "&msg=" + URLEncoder.encode(msg, "UTF-8") + "&type=" + type);
                return;
            }
        } else if ("/doctor/cancel".equals(path)) {
            int regId = parseInt(req.getParameter("regId"), -1);
            if (regId > 0 && registerDao.cancelCall(regId, user.getDoctorId())) {
                msg = "已取消叫号，患者回到候诊队列";
                type = "success";
            } else {
                msg = "取消叫号失败，请刷新后重试";
            }
        } else {
            int regId = parseInt(req.getParameter("regId"), -1);
            int diseaseId = parseInt(req.getParameter("diseaseId"), -1);
            String settleType = "medical".equals(req.getParameter("settleType")) ? "medical"
                    : ("cash".equals(req.getParameter("settleType")) ? "cash" : "");
            String diagnosis = trim(req.getParameter("diagnosis"));
            if (diagnosis.length() > 200) {
                diagnosis = diagnosis.substring(0, 200);
            }
            if (regId <= 0) {
                msg = "接诊参数错误，请刷新后重试";
            } else if (diseaseId <= 0) {
                msg = "请先选择患者病种再完成接诊";
            } else if (settleType.isEmpty()) {
                msg = "请选择本次诊疗的结算方式（医保或自费）";
            } else if (registerDao.visit(regId, user.getDoctorId(), diseaseId, diagnosis, settleType)) {
                if ("medical".equals(settleType)) {
                    // 医保患者接诊完成后直接进入模拟医保系统，自动完成参保核验与预结算
                    SettlementDao.Result pre = settlementDao.preSettle(regId, user.getRealName());
                    msg = pre.isSuccess()
                            ? "接诊完成，已完成医保预结算，请核对费用后确认结算"
                            : "接诊完成，但医保预结算失败：" + pre.getMessage();
                    type = pre.isSuccess() ? "success" : "error";
                    target = "/settle?regId=" + regId;
                } else {
                    msg = "接诊完成，已登记病种与诊断，结算方式：自费结算";
                    type = "success";
                    target = "/doctor/consult?regId=" + regId;
                }
            } else {
                msg = "接诊失败：请确认患者处于就诊中状态且病种有效";
            }
        }
        String sep = target.contains("?") ? "&" : "?";
        resp.sendRedirect(req.getContextPath() + target
                + sep + "msg=" + URLEncoder.encode(msg, "UTF-8") + "&type=" + type);
    }

    private User loginUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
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
