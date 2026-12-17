package com.clinic.servlet;

import com.clinic.dao.DeptDao;
import com.clinic.dao.DiseaseDao;
import com.clinic.dao.DoctorDao;
import com.clinic.dao.FinanceDao;
import com.clinic.dao.ReconDao;
import com.clinic.dao.RefundTaskDao;
import com.clinic.dao.RegisterDao;
import com.clinic.dao.ScheduleDao;
import com.clinic.dao.ScheduleRuleDao;
import com.clinic.dao.StopNoticeDao;
import com.clinic.dao.UserDao;
import com.clinic.model.Disease;
import com.clinic.model.Doctor;
import com.clinic.model.ReconRecord;
import com.clinic.model.ScheduleRule;
import com.clinic.model.User;
import com.clinic.util.AccountUtil;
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
import java.sql.Date;
import java.util.List;

/**
 * 管理端：运营总览、科室/医生/排班/病种目录/账号管理、财务统计与医保对账。
 * 管理员不参与挂号、收费等窗口业务。
 */
@WebServlet(urlPatterns = {
        "/admin/index", "/admin/depts", "/admin/depts/new", "/admin/doctors", "/admin/doctors/new",
        "/admin/notices", "/admin/schedules", "/admin/schedules/new", "/admin/schedule/rules",
        "/admin/schedule/rules/new",
        "/admin/diseases", "/admin/diseases/new", "/admin/diseases/edit",
        "/admin/finance", "/admin/refund-tasks", "/admin/recon", "/admin/recon/history",
        "/admin/users", "/admin/users/new",
        "/admin/dept/add", "/admin/dept/toggle", "/admin/doctor/add", "/admin/doctor/toggle",
        "/admin/schedule/add", "/admin/schedule/quota", "/admin/schedule/cancel",
        "/admin/rule/add", "/admin/rule/generate", "/admin/rule/generate-all",
        "/admin/rule/toggle", "/admin/rule/delete",
        "/admin/disease/add", "/admin/disease/update", "/admin/disease/toggle",
        "/admin/user/add", "/admin/user/reset", "/admin/user/toggle",
        "/admin/notice/transfer", "/admin/notice/refund", "/admin/refund-task/process"})
public class AdminServlet extends HttpServlet {

    private final DeptDao deptDao = new DeptDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final ScheduleDao scheduleDao = new ScheduleDao();
    private final ScheduleRuleDao scheduleRuleDao = new ScheduleRuleDao();
    private final DiseaseDao diseaseDao = new DiseaseDao();
    private final UserDao userDao = new UserDao();
    private final FinanceDao financeDao = new FinanceDao();
    private final ReconDao reconDao = new ReconDao();
    private final RegisterDao registerDao = new RegisterDao();
    private final StopNoticeDao stopNoticeDao = new StopNoticeDao();
    private final RefundTaskDao refundTaskDao = new RefundTaskDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        switch (path) {
            case "/admin/index":
                req.setAttribute("stats", registerDao.todayStats());
                req.setAttribute("finance", financeDao.summary(new Date(System.currentTimeMillis())));
                req.setAttribute("recon", reconDao.summary(new Date(System.currentTimeMillis())));
                req.setAttribute("pendingSettle", registerDao.findPendingSettlement().size());
                req.setAttribute("pendingNotice", stopNoticeDao.findPending().size());
                req.setAttribute("pendingTask", refundTaskDao.findPending(20).size());
                req.setAttribute("scheduleList", scheduleDao.findUpcoming());
                req.getRequestDispatcher("/WEB-INF/views/admin/index.jsp").forward(req, resp);
                break;
            case "/admin/depts":
                req.setAttribute("deptList", deptDao.findAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/depts.jsp").forward(req, resp);
                break;
            case "/admin/depts/new":
                req.setAttribute("deptList", deptDao.findAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/dept_new.jsp").forward(req, resp);
                break;
            case "/admin/doctors":
                req.setAttribute("doctorList", doctorDao.findAllForAdmin());
                req.setAttribute("pendingNotice", stopNoticeDao.findPending().size());
                req.getRequestDispatcher("/WEB-INF/views/admin/doctors.jsp").forward(req, resp);
                break;
            case "/admin/doctors/new":
                req.setAttribute("deptList", deptDao.findAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/doctor_new.jsp").forward(req, resp);
                break;
            case "/admin/notices":
                req.setAttribute("noticeList", stopNoticeDao.findPending());
                req.setAttribute("transferSchedules", scheduleDao.findUpcoming());
                req.getRequestDispatcher("/WEB-INF/views/admin/notices.jsp").forward(req, resp);
                break;
            case "/admin/schedules":
                req.setAttribute("scheduleList", scheduleDao.findUpcoming());
                req.getRequestDispatcher("/WEB-INF/views/admin/schedules.jsp").forward(req, resp);
                break;
            case "/admin/schedules/new":
                req.setAttribute("doctorList", doctorDao.findAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/schedule_new.jsp").forward(req, resp);
                break;
            case "/admin/schedule/rules":
                req.setAttribute("ruleList", scheduleRuleDao.findAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/rules.jsp").forward(req, resp);
                break;
            case "/admin/schedule/rules/new":
                req.setAttribute("doctorList", doctorDao.findAll());
                req.setAttribute("today", java.time.LocalDate.now().toString());
                req.setAttribute("defaultEndDate",
                        java.time.LocalDate.now().plusDays(30).toString());
                req.getRequestDispatcher("/WEB-INF/views/admin/rule_new.jsp").forward(req, resp);
                break;
            case "/admin/diseases":
                req.setAttribute("diseaseList", diseaseDao.findAllForAdmin());
                req.getRequestDispatcher("/WEB-INF/views/admin/diseases.jsp").forward(req, resp);
                break;
            case "/admin/diseases/new":
                req.setAttribute("deptList", deptDao.findAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/disease_form.jsp").forward(req, resp);
                break;
            case "/admin/diseases/edit": {
                int editId = parseInt(req.getParameter("id"), -1);
                com.clinic.model.Disease editDisease = editId <= 0 ? null : diseaseDao.findById(editId);
                if (editDisease == null) {
                    resp.sendRedirect(req.getContextPath() + "/admin/diseases?msg="
                            + URLEncoder.encode("病种不存在", "UTF-8") + "&type=error");
                    return;
                }
                req.setAttribute("editDisease", editDisease);
                req.setAttribute("deptList", deptDao.findAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/disease_form.jsp").forward(req, resp);
                break;
            }
            case "/admin/finance": {
                Date date = parseDate(req.getParameter("date"));
                req.setAttribute("date", date.toString());
                req.setAttribute("summary", financeDao.summary(date));
                req.setAttribute("records", financeDao.findByDate(date));
                req.setAttribute("pendingTask", refundTaskDao.findPending(20).size());
                req.getRequestDispatcher("/WEB-INF/views/admin/finance.jsp").forward(req, resp);
                break;
            }
            case "/admin/refund-tasks":
                req.setAttribute("pendingTasks", refundTaskDao.findPending(20));
                req.getRequestDispatcher("/WEB-INF/views/admin/refund_tasks.jsp").forward(req, resp);
                break;
            case "/admin/recon": {
                Date date = parseDate(req.getParameter("date"));
                req.setAttribute("date", date.toString());
                req.setAttribute("recon", reconDao.summary(date));
                req.getRequestDispatcher("/WEB-INF/views/admin/recon.jsp").forward(req, resp);
                break;
            }
            case "/admin/recon/history":
                req.setAttribute("history", reconDao.findRecent(30));
                req.getRequestDispatcher("/WEB-INF/views/admin/recon_history.jsp").forward(req, resp);
                break;
            case "/admin/users":
                req.setAttribute("userList", userDao.findAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/users.jsp").forward(req, resp);
                break;
            case "/admin/users/new":
                req.getRequestDispatcher("/WEB-INF/views/admin/user_new.jsp").forward(req, resp);
                break;
            default:
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getServletPath();
        String msg;
        String type = "success";
        String target;

        switch (path) {
            case "/admin/dept/add":
                target = "/admin/depts";
                msg = addDept(req);
                type = msg.startsWith("科室") ? "success" : "error";
                break;
            case "/admin/dept/toggle": {
                target = "/admin/depts";
                com.clinic.model.Dept dept = deptDao.findById(parseInt(req.getParameter("id"), -1));
                if (dept == null) {
                    msg = "科室不存在";
                    type = "error";
                } else {
                    int next = dept.getStatus() == 1 ? 0 : 1;
                    msg = deptDao.setStatus(dept.getId(), next)
                            ? "科室【" + dept.getName() + "】已" + (next == 1 ? "启用" : "停用")
                            : "操作失败";
                    type = msg.startsWith("科室") ? "success" : "error";
                }
                break;
            }
            case "/admin/doctor/add":
                target = "/admin/doctors";
                msg = addDoctor(req);
                type = msg.startsWith("医生") ? "success" : "error";
                break;
            case "/admin/doctor/toggle": {
                target = "/admin/doctors";
                Doctor doctor = doctorDao.findById(parseInt(req.getParameter("id"), -1));
                if (doctor == null) {
                    msg = "医生不存在";
                    type = "error";
                } else {
                    int next = doctor.getStatus() == 1 ? 0 : 1;
                    if (doctorDao.setStatus(doctor.getId(), next)) {
                        if (next == 0) {
                            int notices = stopNoticeDao.createForDoctor(doctor.getId());
                            msg = doctor.getName() + " 已停诊，已生成 " + notices
                                    + " 条已挂号患者待通知记录，请到停诊待处理页面办理转诊或退号";
                        } else {
                            msg = doctor.getName() + " 已恢复在岗";
                        }
                        type = "success";
                    } else {
                        msg = "操作失败";
                        type = "error";
                    }
                }
                break;
            }
            case "/admin/schedule/add":
                target = "/admin/schedules";
                msg = addSchedule(req);
                type = msg.startsWith("排班") ? "success" : "error";
                break;
            case "/admin/schedule/quota": {
                target = "/admin/schedules";
                int id = parseInt(req.getParameter("id"), -1);
                int addNum = parseInt(req.getParameter("addNum"), -1);
                if (addNum <= 0 || addNum > 100) {
                    msg = "加号数量需在 1 ~ 100 之间";
                    type = "error";
                } else if (scheduleDao.addQuota(id, addNum)) {
                    msg = "已追加 " + addNum + " 个号源";
                    type = "success";
                } else {
                    msg = "加号失败：号源上限 200";
                    type = "error";
                }
                break;
            }
            case "/admin/schedule/cancel": {
                target = "/admin/schedules";
                int id = parseInt(req.getParameter("id"), -1);
                msg = scheduleDao.cancelIfUnused(id)
                        ? "排班已取消" : "取消失败：该排班已有挂号记录或号源已使用";
                type = msg.startsWith("排班") ? "success" : "error";
                break;
            }
            case "/admin/rule/add": {
                target = "/admin/schedule/rules";
                msg = addScheduleRule(req);
                type = msg.startsWith("周期规则") ? "success" : "error";
                break;
            }
            case "/admin/rule/generate": {
                target = "/admin/schedule/rules";
                int generated = scheduleRuleDao.generate(parseInt(req.getParameter("id"), -1));
                if (generated >= 0) {
                    msg = "规则执行完成，新增 " + generated + " 条排班（已存在的自动跳过）";
                    type = "success";
                } else if (generated == -3) {
                    msg = "规则已停用，请先启用再生成排班";
                    type = "error";
                } else {
                    msg = "规则执行失败：规则不存在或日期范围无效";
                    type = "error";
                }
                break;
            }
            case "/admin/rule/generate-all": {
                target = "/admin/schedule/rules";
                int generated = scheduleRuleDao.generateAll();
                msg = "全部启用规则执行完成，新增 " + generated + " 条排班";
                type = "success";
                break;
            }
            case "/admin/rule/toggle": {
                target = "/admin/schedule/rules";
                ScheduleRule rule = scheduleRuleDao.findById(parseInt(req.getParameter("id"), -1));
                if (rule == null) {
                    msg = "周期规则不存在";
                    type = "error";
                } else {
                    int next = rule.getStatus() == 1 ? 0 : 1;
                    msg = scheduleRuleDao.setStatus(rule.getId(), next)
                            ? "周期规则已" + (next == 1 ? "启用" : "停用") : "操作失败";
                    type = msg.startsWith("周期规则") ? "success" : "error";
                }
                break;
            }
            case "/admin/rule/delete": {
                target = "/admin/schedule/rules";
                msg = scheduleRuleDao.delete(parseInt(req.getParameter("id"), -1))
                        ? "周期规则已删除，已生成的排班保留" : "删除失败：规则不存在";
                type = msg.startsWith("周期规则") ? "success" : "error";
                break;
            }
            case "/admin/disease/add":
                target = "/admin/diseases";
                msg = addDisease(req);
                type = msg.startsWith("病种") ? "success" : "error";
                break;
            case "/admin/disease/update": {
                target = "/admin/diseases";
                int id = parseInt(req.getParameter("id"), -1);
                msg = updateDisease(req, id);
                type = msg.startsWith("病种") ? "success" : "error";
                break;
            }
            case "/admin/disease/toggle": {
                target = "/admin/diseases";
                Disease disease = diseaseDao.findById(parseInt(req.getParameter("id"), -1));
                if (disease == null) {
                    msg = "病种不存在";
                    type = "error";
                } else {
                    int next = disease.getStatus() == 1 ? 0 : 1;
                    msg = diseaseDao.setStatus(disease.getId(), next)
                            ? disease.getName() + " 已" + (next == 1 ? "启用" : "停用") : "操作失败";
                    type = next == 1 ? "success" : "error";
                }
                break;
            }
            case "/admin/recon": {
                Date date = parseDate(req.getParameter("date"));
                ReconRecord record = reconDao.summary(date);
                User user = loginUser(req);
                int id = reconDao.save(record, user == null ? "system" : user.getRealName());
                msg = id > 0 ? "对账完成：" + record.getStatus() + "，" + record.getMessage()
                        : "对账保存失败，请重试";
                type = id > 0 ? "success" : "error";
                target = "/admin/recon?date=" + date;
                break;
            }
            case "/admin/user/add":
                target = "/admin/users";
                msg = addUser(req);
                type = msg.startsWith("账号") ? "success" : "error";
                break;
            case "/admin/user/reset": {
                target = "/admin/users";
                int id = parseInt(req.getParameter("id"), -1);
                String password = trim(req.getParameter("password"));
                if (password.length() < 6) {
                    msg = "新密码至少 6 位";
                    type = "error";
                } else {
                    msg = userDao.resetPassword(id, password) ? "密码已重置" : "重置失败";
                    type = msg.startsWith("密码") ? "success" : "error";
                }
                break;
            }
            case "/admin/user/toggle": {
                target = "/admin/users";
                int id = parseInt(req.getParameter("id"), -1);
                User current = loginUser(req);
                if (current != null && current.getId() == id) {
                    msg = "不能停用当前登录账号";
                    type = "error";
                    break;
                }
                List<User> users = userDao.findAll();
                User targetUser = null;
                for (User u : users) {
                    if (u.getId() == id) {
                        targetUser = u;
                        break;
                    }
                }
                if (targetUser == null) {
                    msg = "账号不存在";
                    type = "error";
                } else {
                    int next = targetUser.getStatus() == 1 ? 0 : 1;
                    msg = userDao.setStatus(id, next)
                            ? targetUser.getUsername() + " 已" + (next == 1 ? "启用" : "停用") : "操作失败";
                    type = next == 1 ? "success" : "error";
                }
                break;
            }
            case "/admin/notice/transfer": {
                target = "/admin/notices";
                User operator = loginUser(req);
                RegisterDao.Result result = stopNoticeDao.transfer(
                        parseInt(req.getParameter("noticeId"), -1),
                        parseInt(req.getParameter("scheduleId"), -1),
                        operator == null ? "系统管理员" : operator.getRealName());
                msg = result.getMessage();
                type = result.isSuccess() ? "success" : "error";
                break;
            }
            case "/admin/notice/refund": {
                target = "/admin/notices";
                User operator = loginUser(req);
                RegisterDao.Result result = stopNoticeDao.refund(
                        parseInt(req.getParameter("noticeId"), -1),
                        operator == null ? "系统管理员" : operator.getRealName());
                msg = result.getMessage();
                type = result.isSuccess() ? "success" : "error";
                break;
            }
            case "/admin/refund-task/process": {
                target = "/admin/refund-tasks";
                int taskId = parseInt(req.getParameter("id"), -1);
                User operator = loginUser(req);
                msg = refundTaskDao.markDone(taskId, "管理员已核实并完成退款兜底处理",
                        operator == null ? "系统管理员" : operator.getRealName())
                        ? "退款兜底任务已处理完成" : "处理失败：任务不存在或已处理";
                type = msg.startsWith("退款") ? "success" : "error";
                break;
            }
            default:
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
        }
        resp.sendRedirect(req.getContextPath() + target
                + (target.contains("?") ? "&" : "?")
                + "msg=" + URLEncoder.encode(msg, "UTF-8") + "&type=" + type);
    }

    private String addDept(HttpServletRequest req) {
        String name = trim(req.getParameter("name"));
        String location = trim(req.getParameter("location"));
        int parentId = parseInt(req.getParameter("parentId"), 0);
        if (name.isEmpty()) {
            return "科室名称不能为空";
        }
        if (parentId > 0 && deptDao.findById(parentId) == null) {
            return "上级科室不存在";
        }
        return deptDao.insert(name, location, parentId > 0 ? parentId : null)
                ? "科室【" + name + "】创建成功" : "创建失败：科室名称已存在";
    }

    private String addDoctor(HttpServletRequest req) {
        String name = trim(req.getParameter("name"));
        int deptId = parseInt(req.getParameter("deptId"), -1);
        String title = trim(req.getParameter("title"));
        BigDecimal regFee = parseMoney(req.getParameter("regFee"));
        if (name.isEmpty()) {
            return "医生姓名不能为空";
        }
        if (deptId <= 0) {
            return "请选择所属科室";
        }
        if (regFee == null || regFee.signum() < 0) {
            return "挂号费格式不正确";
        }
        int newDoctorId = doctorDao.insert(name, deptId, title, regFee);
        if (newDoctorId <= 0) {
            return "创建失败，请检查科室或稍后重试";
        }
        String username = uniqueDoctorUsername(name);
        boolean accountCreated = userDao.insert(username, AccountUtil.DEFAULT_PASSWORD, name, "doctor", newDoctorId);
        if (!accountCreated) {
            return "医生【" + name + "】创建成功，但登录账号创建失败，请在账号管理中补建";
        }
        return "医生【" + name + "】创建成功，默认账号：" + username
                + "，初始密码：" + AccountUtil.DEFAULT_PASSWORD;
    }

    private String addSchedule(HttpServletRequest req) {
        int doctorId = parseInt(req.getParameter("doctorId"), -1);
        String workDate = trim(req.getParameter("workDate"));
        String period = trim(req.getParameter("period"));
        int totalNum = parseInt(req.getParameter("totalNum"), -1);
        Doctor doctor = doctorDao.findById(doctorId);
        if (doctor == null || doctor.getStatus() != 1) {
            return "请选择在岗医生";
        }
        if (!"AM".equals(period) && !"PM".equals(period)) {
            return "请选择出诊时段";
        }
        if (totalNum <= 0 || totalNum > 200) {
            return "限号数量需在 1 ~ 200 之间";
        }
        try {
            Date date = Date.valueOf(workDate);
            if (date.before(new Date(System.currentTimeMillis()))) {
                return "出诊日期不能早于今天";
            }
            if (scheduleDao.insert(doctorId, doctor.getDeptId(), date, period, totalNum)) {
                return "排班创建成功：" + doctor.getName() + " " + workDate
                        + ("AM".equals(period) ? " 上午" : " 下午") + " 限号 " + totalNum;
            }
            return "排班创建失败：该医生当天该时段已存在排班";
        } catch (IllegalArgumentException e) {
            return "出诊日期格式不正确";
        }
    }

    private String addScheduleRule(HttpServletRequest req) {
        int doctorId = parseInt(req.getParameter("doctorId"), -1);
        String period = trim(req.getParameter("period"));
        int totalNum = parseInt(req.getParameter("totalNum"), -1);
        String startText = trim(req.getParameter("startDate"));
        String endText = trim(req.getParameter("endDate"));
        Doctor doctor = doctorDao.findById(doctorId);
        if (doctor == null || doctor.getStatus() != 1) {
            return "请选择在岗医生";
        }
        String weekdays = joinWeekdays(req.getParameterValues("weekdays"));
        if (weekdays.isEmpty()) {
            return "请至少选择一个生效星期";
        }
        if (!"AM".equals(period) && !"PM".equals(period) && !"ALL".equals(period)) {
            return "请选择排班时段";
        }
        if (totalNum <= 0 || totalNum > 200) {
            return "限号数量需在 1 ~ 200 之间";
        }
        try {
            Date start = Date.valueOf(startText);
            Date end = Date.valueOf(endText);
            Date today = new Date(System.currentTimeMillis());
            if (start.before(today)) {
                return "规则开始日期不能早于今天";
            }
            if (end.before(start)) {
                return "规则结束日期不能早于开始日期";
            }
            if (end.toLocalDate().toEpochDay() - start.toLocalDate().toEpochDay() > 366) {
                return "规则日期跨度不能超过 366 天";
            }
            ScheduleRule rule = new ScheduleRule();
            rule.setDoctorId(doctor.getId());
            rule.setDeptId(doctor.getDeptId());
            rule.setWeekdays(weekdays);
            rule.setPeriod(period);
            rule.setTotalNum(totalNum);
            rule.setStartDate(start);
            rule.setEndDate(end);
            int ruleId = scheduleRuleDao.insert(rule);
            if (ruleId <= 0) {
                return "周期规则创建失败，请重试";
            }
            int generated = scheduleRuleDao.generate(ruleId);
            return "周期规则创建成功：" + doctor.getName() + " 按周自动排班，已生成 "
                    + Math.max(generated, 0) + " 条排班";
        } catch (IllegalArgumentException e) {
            return "日期格式不正确";
        }
    }

    private String joinWeekdays(String[] values) {
        if (values == null || values.length == 0) {
            return "";
        }
        java.util.TreeSet<Integer> days = new java.util.TreeSet<>();
        for (String value : values) {
            try {
                int day = Integer.parseInt(value);
                if (day >= 1 && day <= 7) {
                    days.add(day);
                }
            } catch (Exception ignored) {
                // 忽略非法星期值
            }
        }
        StringBuilder text = new StringBuilder();
        for (Integer day : days) {
            if (text.length() > 0) {
                text.append(",");
            }
            text.append(day);
        }
        return text.toString();
    }

    private String addDisease(HttpServletRequest req) {
        String name = trim(req.getParameter("name"));
        int deptId = parseInt(req.getParameter("deptId"), -1);
        BigDecimal treatFee = parseMoney(req.getParameter("treatFee"));
        BigDecimal ratio = parsePercent(req.getParameter("insuranceRatio"));
        String description = trim(req.getParameter("description"));
        String itemCode = trim(req.getParameter("itemCode"));
        String itemName = trim(req.getParameter("itemName"));
        String category = "乙".equals(req.getParameter("category")) ? "乙" : "甲";
        BigDecimal selfRatio = parsePercent(req.getParameter("selfRatio"));
        if (name.isEmpty()) {
            return "病种名称不能为空";
        }
        if (deptId <= 0) {
            return "请选择所属科室";
        }
        if (treatFee == null || treatFee.signum() < 0) {
            return "诊疗费格式不正确";
        }
        if (ratio == null || ratio.signum() < 0 || ratio.compareTo(BigDecimal.ONE) > 0) {
            return "医保比例需在 0 ~ 100 之间";
        }
        if (itemCode.isEmpty()) {
            return "医保项目编码不能为空";
        }
        if (selfRatio == null || selfRatio.signum() < 0 || selfRatio.compareTo(BigDecimal.ONE) > 0) {
            return "乙类自付比例需在 0 ~ 100 之间";
        }
        return diseaseDao.insert(name, deptId, treatFee, ratio, description,
                itemCode, itemName, category, selfRatio)
                ? "病种【" + name + "】创建成功" : "创建失败：病种名称或医保编码重复";
    }

    private String updateDisease(HttpServletRequest req, int id) {
        if (diseaseDao.findById(id) == null) {
            return "病种不存在";
        }
        String name = trim(req.getParameter("name"));
        BigDecimal treatFee = parseMoney(req.getParameter("treatFee"));
        BigDecimal ratio = parsePercent(req.getParameter("insuranceRatio"));
        String description = trim(req.getParameter("description"));
        String itemCode = trim(req.getParameter("itemCode"));
        String itemName = trim(req.getParameter("itemName"));
        String category = "乙".equals(req.getParameter("category")) ? "乙" : "甲";
        BigDecimal selfRatio = parsePercent(req.getParameter("selfRatio"));
        if (name.isEmpty()) {
            return "病种名称不能为空";
        }
        if (treatFee == null || treatFee.signum() < 0) {
            return "诊疗费格式不正确";
        }
        if (ratio == null || ratio.signum() < 0 || ratio.compareTo(BigDecimal.ONE) > 0) {
            return "医保比例需在 0 ~ 100 之间";
        }
        if (itemCode.isEmpty()) {
            return "医保项目编码不能为空";
        }
        if (selfRatio == null || selfRatio.signum() < 0 || selfRatio.compareTo(BigDecimal.ONE) > 0) {
            return "乙类自付比例需在 0 ~ 100 之间";
        }
        return diseaseDao.update(id, name, treatFee, ratio, description,
                itemCode, itemName, category, selfRatio)
                ? "病种【" + name + "】已更新" : "更新失败：名称或编码重复";
    }

    private String addUser(HttpServletRequest req) {
        String realName = trim(req.getParameter("realName"));
        String role = trim(req.getParameter("role"));
        if ("doctor".equals(role)) {
            return "医生账号请在医生管理中新增医生档案时自动创建";
        }
        if (!"admin".equals(role) && !"window".equals(role)) {
            return "请选择有效角色";
        }

        String username;
        String password = AccountUtil.DEFAULT_PASSWORD;
        if ("window".equals(role)) {
            if (realName.isEmpty()) {
                return "收费员姓名不能为空";
            }
            username = uniqueCashierUsername();
        } else {
            if (realName.isEmpty()) {
                return "管理员姓名不能为空";
            }
            username = trim(req.getParameter("username"));
            String inputPassword = trim(req.getParameter("password"));
            if (username.isEmpty()) {
                return "请填写管理员登录账号";
            }
            if (!inputPassword.isEmpty()) {
                password = inputPassword;
            }
            if (password.length() < 6) {
                return "初始密码至少 6 位";
            }
        }

        return userDao.insert(username, password, realName, role, null)
                ? "账号创建成功：账号 " + username + "，初始密码 " + password
                : "创建失败：账号已存在";
    }

    private String uniqueDoctorUsername(String name) {
        String base = AccountUtil.doctorUsername(name);
        String username = base;
        int suffix = 2;
        while (userDao.existsUsername(username)) {
            username = base + suffix;
            suffix++;
        }
        return username;
    }

    private String uniqueCashierUsername() {
        String username;
        do {
            username = AccountUtil.cashierUsername();
        } while (userDao.existsUsername(username));
        return username;
    }

    private User loginUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
    }

    private BigDecimal parseMoney(String value) {
        try {
            return new BigDecimal(trim(value)).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            return null;
        }
    }

    private BigDecimal parsePercent(String value) {
        BigDecimal percent = parseMoney(value);
        return percent == null ? null : percent.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
    }

    private Date parseDate(String value) {
        try {
            return Date.valueOf(value);
        } catch (Exception e) {
            return new Date(System.currentTimeMillis());
        }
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
