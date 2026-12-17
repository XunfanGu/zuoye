package com.clinic.servlet;

import com.clinic.dao.DeptDao;
import com.clinic.dao.PatientDao;
import com.clinic.dao.RegisterDao;
import com.clinic.dao.ScheduleDao;
import com.clinic.model.RegisterView;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/**
 * 人工窗口端页面控制器（挂号、建档、退号查询、收费结算）
 */
@WebServlet(urlPatterns = {"/window/index", "/window/patient", "/window/patients",
        "/window/patient/manage", "/window/register", "/window/register/detail",
        "/window/registers", "/window/settlements"})
public class WindowServlet extends HttpServlet {

    private final RegisterDao registerDao = new RegisterDao();
    private final DeptDao deptDao = new DeptDao();
    private final ScheduleDao scheduleDao = new ScheduleDao();
    private final PatientDao patientDao = new PatientDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        switch (path) {
            case "/window/index":
                req.setAttribute("stats", registerDao.todayStats());
                req.getRequestDispatcher("/WEB-INF/views/window/index.jsp").forward(req, resp);
                break;
            case "/window/patient":
                req.getRequestDispatcher("/WEB-INF/views/window/patient_add.jsp").forward(req, resp);
                break;
            case "/window/patients":
                req.setAttribute("recentList", patientDao.findRecent(20));
                req.getRequestDispatcher("/WEB-INF/views/window/patient_list.jsp").forward(req, resp);
                break;
            case "/window/patient/manage":
                req.setAttribute("recentChangeList", patientDao.findRecentChangeLogs(20));
                req.getRequestDispatcher("/WEB-INF/views/window/patient_manage.jsp").forward(req, resp);
                break;
            case "/window/register": {
                java.time.LocalDate today = java.time.LocalDate.now();
                java.sql.Date selectedDate = parseVisitDate(req.getParameter("date"), today);
                req.setAttribute("deptList", deptDao.findActive());
                req.setAttribute("today", today.toString());
                req.setAttribute("selectedDate", selectedDate.toString());
                req.setAttribute("scheduleList", scheduleDao.findAvailableByDate(selectedDate));
                req.getRequestDispatcher("/WEB-INF/views/window/register.jsp").forward(req, resp);
                break;
            }
            case "/window/registers":
                req.setAttribute("list", registerDao.findTodayAll());
                req.getRequestDispatcher("/WEB-INF/views/window/registers.jsp").forward(req, resp);
                break;
            case "/window/register/detail": {
                RegisterView reg = registerDao.findById(
                        parseInt(req.getParameter("regId"), -1));
                if (reg == null) {
                    resp.sendRedirect(req.getContextPath() + "/window/registers?msg="
                            + java.net.URLEncoder.encode("挂号单不存在", "UTF-8") + "&type=error");
                    return;
                }
                req.setAttribute("item", reg);
                req.getRequestDispatcher("/WEB-INF/views/window/register_detail.jsp").forward(req, resp);
                break;
            }
            case "/window/settlements": {
                List<RegisterView> pending = registerDao.findPendingSettlement();
                int medicalCount = 0;
                int cashCount = 0;
                BigDecimal feeTotal = BigDecimal.ZERO;
                for (RegisterView item : pending) {
                    if ("medical".equals(item.getSettleType())) {
                        medicalCount++;
                    } else {
                        cashCount++;
                    }
                    if (item.getTreatFee() != null) {
                        feeTotal = feeTotal.add(item.getTreatFee());
                    }
                }
                req.setAttribute("list", pending);
                req.setAttribute("medicalCount", medicalCount);
                req.setAttribute("cashCount", cashCount);
                req.setAttribute("feeTotal", feeTotal);
                req.getRequestDispatcher("/WEB-INF/views/window/settlements.jsp").forward(req, resp);
                break;
            }
            default:
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private java.sql.Date parseVisitDate(String value, java.time.LocalDate today) {
        if (value == null || value.trim().isEmpty()) {
            return java.sql.Date.valueOf(today);
        }
        try {
            java.sql.Date date = java.sql.Date.valueOf(value.trim());
            return date.before(java.sql.Date.valueOf(today))
                    ? java.sql.Date.valueOf(today) : date;
        } catch (Exception e) {
            return java.sql.Date.valueOf(today);
        }
    }
}
