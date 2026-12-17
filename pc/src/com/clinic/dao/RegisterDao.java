package com.clinic.dao;

import com.clinic.model.RegisterView;
import com.clinic.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RegisterDao {

    private static final String BASE_SQL =
            "SELECT r.id, r.patient_id, p.patient_no, p.medical_no, p.name AS patient_name, p.id_card, p.phone, "
            + "r.schedule_id, r.reg_fee, r.pay_type, r.settle_type, r.status, r.channel, "
            + "r.is_over, r.refund_reason, r.refund_time, r.refund_operator, r.receipt_status, "
            + "r.create_time, r.visit_time, r.call_time, "
            + "r.disease_id, r.treat_fee, r.diagnosis, r.settle_status, r.settle_time, "
            + "dis.name AS disease_name, dis.insurance_ratio, "
            + "s.work_date, s.period, d.name AS doctor_name, d.title AS doctor_title, dp.name AS dept_name "
            + "FROM register r "
            + "JOIN patient p ON r.patient_id = p.id "
            + "JOIN schedule s ON r.schedule_id = s.id "
            + "JOIN doctor d ON s.doctor_id = d.id "
            + "JOIN dept dp ON s.dept_id = dp.id "
            + "LEFT JOIN disease dis ON r.disease_id = dis.id ";

    public static class Result {
        private final boolean success;
        private final String message;
        private final int regId;

        public Result(boolean success, String message, int regId) {
            this.success = success;
            this.message = message;
            this.regId = regId;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public int getRegId() {
            return regId;
        }
    }

    /**
     * 挂号核心：事务 + 原子扣减号源，防止并发超卖。
     * 挂号费统一按现金收取，医保/自费结算方式由接诊医生指定。
     */
    public Result create(int patientId, int scheduleId, String channel) {
        return create(patientId, scheduleId, channel, false, "系统", "");
    }

    /**
     * 挂号：overQuota=true 时为窗口强制加号（超挂），允许在号源已满时继续挂号，
     * 并写入授权留痕；任何环节失败都会登记退款兜底任务。
     */
    public Result create(int patientId, int scheduleId, String channel, boolean overQuota,
                         String operator, String reason) {
        String feeSql = "SELECT d.reg_fee, s.work_date FROM schedule s "
                + "JOIN doctor d ON s.doctor_id = d.id WHERE s.id = ?";
        String patientSql = "SELECT id FROM patient WHERE id = ? AND merged_to IS NULL";
        String deductSql = "UPDATE schedule SET remain_num = remain_num - 1 WHERE id = ? AND remain_num > 0";
        String regSql = "INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, is_over) "
                + "VALUES (?, ?, ?, 'cash', 1, ?, ?)";
        String financeSql = "INSERT INTO finance_record (reg_id, pay_type, amount, remark) VALUES (?, ?, ?, ?)";
        String overLogSql = "INSERT INTO over_quota_log (schedule_id, patient_id, reg_id, operator, reason) "
                + "VALUES (?, ?, ?, ?, ?)";
        BigDecimal fee = BigDecimal.ZERO;

        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(patientSql)) {
                    ps.setInt(1, patientId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new Result(false, "患者不存在或档案已合并，请先建档", 0);
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(feeSql)) {
                    ps.setInt(1, scheduleId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new Result(false, "排班不存在或已失效", 0);
                        }
                        java.sql.Date workDate = rs.getDate("work_date");
                        if (workDate != null && workDate.toLocalDate().isBefore(LocalDate.now())) {
                            conn.rollback();
                            return new Result(false, "该号源就诊日期已过，请选择今日或以后日期", 0);
                        }
                        fee = rs.getBigDecimal("reg_fee");
                    }
                }

                int count;
                try (PreparedStatement ps = conn.prepareStatement(deductSql)) {
                    ps.setInt(1, scheduleId);
                    count = ps.executeUpdate();
                }
                if (!overQuota && count == 0) {
                    conn.rollback();
                    return new Result(false, "号源已满，请选择其他排班", 0);
                }

                int regId;
                try (PreparedStatement ps = conn.prepareStatement(regSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, patientId);
                    ps.setInt(2, scheduleId);
                    ps.setBigDecimal(3, fee);
                    ps.setString(4, channel);
                    ps.setInt(5, overQuota ? 1 : 0);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        regId = keys.getInt(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(financeSql)) {
                    ps.setInt(1, regId);
                    ps.setString(2, "cash");
                    ps.setBigDecimal(3, fee);
                    ps.setString(4, overQuota ? "挂号收费（强制加号）" : "挂号收费");
                    ps.executeUpdate();
                }

                if (overQuota) {
                    try (PreparedStatement ps = conn.prepareStatement(overLogSql)) {
                        ps.setInt(1, scheduleId);
                        ps.setInt(2, patientId);
                        ps.setInt(3, regId);
                        ps.setString(4, operator);
                        ps.setString(5, reason == null || reason.trim().isEmpty()
                                ? "窗口强制加号" : reason.trim());
                        ps.executeUpdate();
                    }
                }

                conn.commit();
                return new Result(true, overQuota ? "挂号成功（强制加号）" : "挂号成功", regId);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new RefundTaskDao().enqueue(0, "REGISTER_FAIL", fee,
                    "挂号失败自动退款兜底：" + e.getMessage(), operator);
            return new Result(false, "系统繁忙，挂号失败，已登记退款兜底任务，请稍后在财务页处理", 0);
        }
    }

    /**
     * 退号退费：退号原因必填，校验就诊时间窗口，原票据作废，
     * 号源回补、财务负数红冲并写入独立退费审计日志，全程事务。
     */
    public Result refund(int regId) {
        return refund(regId, "未填写（系统调用）", "系统", "window");
    }

    public Result refund(int regId, String reason, String operator, String channel) {
        if (reason == null || reason.trim().isEmpty()) {
            return new Result(false, "请填写退号原因后再提交", 0);
        }
        String lockSql = "SELECT r.id, r.reg_fee, r.pay_type, r.status, r.schedule_id, r.is_over, "
                + "s.work_date, s.period FROM register r JOIN schedule s ON r.schedule_id = s.id "
                + "WHERE r.id = ? FOR UPDATE";
        String updateRegSql = "UPDATE register SET status = 3, refund_reason = ?, refund_time = NOW(), "
                + "refund_operator = ?, receipt_status = 0 WHERE id = ? AND status = 1";
        String restoreSql = "UPDATE schedule SET remain_num = remain_num + 1 WHERE id = ?";
        String restoreOverSql = "UPDATE schedule SET remain_num = remain_num + 1 "
                + "WHERE id = ? AND remain_num < total_num";
        String financeSql = "INSERT INTO finance_record (reg_id, pay_type, amount, remark) VALUES (?, ?, ?, ?)";
        String auditSql = "INSERT INTO refund_audit_log (reg_id, operator_name, reason, amount, channel, result) "
                + "VALUES (?, ?, ?, ?, ?, 'SUCCESS')";

        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal fee;
                String payType;
                int status;
                int scheduleId;
                int isOver;
                java.sql.Date workDate;
                String period;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, regId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new Result(false, "挂号单不存在", 0);
                        }
                        fee = rs.getBigDecimal("reg_fee");
                        payType = rs.getString("pay_type");
                        status = rs.getInt("status");
                        scheduleId = rs.getInt("schedule_id");
                        isOver = rs.getInt("is_over");
                        workDate = rs.getDate("work_date");
                        period = rs.getString("period");
                    }
                }
                if (status == 2) {
                    conn.rollback();
                    return new Result(false, "该挂号单已接诊，不能退号", 0);
                }
                if (status == 4) {
                    conn.rollback();
                    return new Result(false, "该患者已叫号就诊中，请医生先取消叫号再退号", 0);
                }
                if (status == 3) {
                    conn.rollback();
                    return new Result(false, "该挂号单已退号，请勿重复操作", 0);
                }
                String windowError = checkRefundWindow(workDate, period);
                if (windowError != null) {
                    conn.rollback();
                    return new Result(false, windowError, 0);
                }

                try (PreparedStatement ps = conn.prepareStatement(updateRegSql)) {
                    ps.setString(1, reason.trim());
                    ps.setString(2, operator);
                    ps.setInt(3, regId);
                    if (ps.executeUpdate() == 0) {
                        conn.rollback();
                        return new Result(false, "退号失败，状态已变更", 0);
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(isOver == 1 ? restoreOverSql : restoreSql)) {
                    ps.setInt(1, scheduleId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(financeSql)) {
                    ps.setInt(1, regId);
                    ps.setString(2, payType);
                    ps.setBigDecimal(3, fee.negate());
                    ps.setString(4, "退号退费红冲：" + reason.trim());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(auditSql)) {
                    ps.setInt(1, regId);
                    ps.setString(2, operator);
                    ps.setString(3, reason.trim());
                    ps.setBigDecimal(4, fee);
                    ps.setString(5, channel);
                    ps.executeUpdate();
                }
                conn.commit();
                return new Result(true, "退号成功，退号原因已记录，原票据已作废", regId);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new RefundTaskDao().enqueue(regId, "REFUND_FAIL", BigDecimal.ZERO,
                    "退号退费异常兜底：" + reason, operator);
            return new Result(false, "系统繁忙，退号失败，已登记退款兜底任务，请稍后在财务页处理", 0);
        }
    }

    /**
     * 退号时间窗口：过期日期不可退；当天超过上午 12:00 / 下午 17:30 截止时间不可退。
     */
    private String checkRefundWindow(java.sql.Date workDate, String period) {
        if (workDate == null) {
            return null;
        }
        LocalDate today = LocalDate.now();
        LocalDate visitDate = workDate.toLocalDate();
        if (visitDate.isBefore(today)) {
            return "该挂号单就诊日期已过，超过退号时间窗口，不能退号";
        }
        if (visitDate.isEqual(today)) {
            LocalTime now = LocalTime.now();
            LocalTime deadline = "AM".equals(period) ? LocalTime.NOON : LocalTime.of(17, 30);
            if (!now.isBefore(deadline)) {
                return "已超过当前就诊时段退号截止时间（上午 12:00 / 下午 17:30）";
            }
        }
        return null;
    }

    /**
     * 叫号：候诊(1) -> 就诊中(4)。单诊室规则：同一医生同时只允许一位就诊中患者。
     */
    public Result call(int regId, int doctorId) {
        String busySql = "SELECT r.id, p.name FROM register r "
                + "JOIN schedule s ON r.schedule_id = s.id "
                + "JOIN patient p ON r.patient_id = p.id "
                + "WHERE s.doctor_id = ? AND s.work_date = CURDATE() AND r.status = 4 "
                + "ORDER BY r.call_time DESC LIMIT 1 FOR UPDATE";
        String callSql = "UPDATE register r JOIN schedule s ON r.schedule_id = s.id "
                + "SET r.status = 4, r.call_time = NOW() "
                + "WHERE r.id = ? AND s.doctor_id = ? AND s.work_date = CURDATE() AND r.status = 1";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(busySql)) {
                    ps.setInt(1, doctorId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            conn.rollback();
                            return new Result(false, "当前已有就诊中患者（R" + rs.getInt("id") + " "
                                    + rs.getString("name") + "），请先完成接诊", 0);
                        }
                    }
                }
                int count;
                try (PreparedStatement ps = conn.prepareStatement(callSql)) {
                    ps.setInt(1, regId);
                    ps.setInt(2, doctorId);
                    count = ps.executeUpdate();
                }
                if (count == 0) {
                    conn.rollback();
                    return new Result(false, "叫号失败：该患者可能已退号、已被叫号或已完成接诊", 0);
                }
                conn.commit();
                return new Result(true, "叫号成功", regId);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new Result(false, "系统繁忙，叫号失败", 0);
        }
    }

    /**
     * 叫下一位：按挂号时间顺序取当前医生最早的候诊患者
     */
    public Result callNext(int doctorId) {
        String nextSql = "SELECT r.id FROM register r JOIN schedule s ON r.schedule_id = s.id "
                + "WHERE s.doctor_id = ? AND s.work_date = CURDATE() AND r.status = 1 "
                + "ORDER BY r.create_time ASC, r.id ASC LIMIT 1";
        int nextRegId = 0;
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(nextSql)) {
            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    nextRegId = rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new Result(false, "系统繁忙，叫号失败", 0);
        }
        if (nextRegId == 0) {
            return new Result(false, "当前没有候诊患者", 0);
        }
        return call(nextRegId, doctorId);
    }

    /**
     * 取消叫号：就诊中(4) -> 候诊(1)，患者回到队列
     */
    public boolean cancelCall(int regId, int doctorId) {
        String sql = "UPDATE register r JOIN schedule s ON r.schedule_id = s.id "
                + "SET r.status = 1, r.call_time = NULL "
                + "WHERE r.id = ? AND s.doctor_id = ? AND r.status = 4";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, regId);
            ps.setInt(2, doctorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 完成接诊：就诊中(4) -> 已接诊(2)，登记病种、诊疗费、诊断医嘱，
     * 并由接诊医生指定结算方式（medical医保 / cash自费）。
     */
    public boolean visit(int regId, int doctorId, int diseaseId, String diagnosis, String settleType) {
        String sql = "UPDATE register r "
                + "JOIN schedule s ON r.schedule_id = s.id "
                + "JOIN disease dis ON dis.id = ? AND dis.status = 1 "
                + "SET r.status = 2, r.visit_time = NOW(), r.settle_type = ?, "
                + "    r.disease_id = dis.id, r.treat_fee = dis.treat_fee, r.diagnosis = ? "
                + "WHERE r.id = ? AND s.doctor_id = ? AND r.status = 4";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, diseaseId);
            ps.setString(2, settleType);
            ps.setString(3, diagnosis);
            ps.setInt(4, regId);
            ps.setInt(5, doctorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<RegisterView> findTodayAll() {
        return query(BASE_SQL + "WHERE s.work_date = CURDATE() ORDER BY r.create_time DESC");
    }

    public List<RegisterView> findByDoctorToday(int doctorId) {
        return query(BASE_SQL + "WHERE s.work_date = CURDATE() AND d.id = ? "
                + "ORDER BY CASE r.status WHEN 4 THEN 0 WHEN 1 THEN 1 WHEN 2 THEN 2 ELSE 3 END, "
                + "r.create_time ASC", doctorId);
    }

    /**
     * 已接诊且未结算的记录（医保结算台）
     */
    public List<RegisterView> findPendingSettlement() {
        return query(BASE_SQL + "WHERE r.status = 2 AND r.settle_status = 0 "
                + "ORDER BY r.visit_time ASC, r.id ASC");
    }

    public RegisterView findById(int regId) {
        List<RegisterView> list = query(BASE_SQL + "WHERE r.id = ?", regId);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 手机端：患者本人的挂号记录（含已退号与已接诊）。
     */
    public List<RegisterView> findByPatient(int patientId) {
        return query(BASE_SQL + "WHERE r.patient_id = ? ORDER BY r.create_time DESC, r.id DESC LIMIT 100",
                patientId);
    }

    /**
     * 按挂号单与医生查询，防止医生打开他人患者
     */
    public RegisterView findByIdForDoctor(int regId, int doctorId) {
        List<RegisterView> list = query(BASE_SQL + "WHERE r.id = ? AND d.id = ?", regId, doctorId);
        return list.isEmpty() ? null : list.get(0);
    }

    public Map<String, Object> todayStats() {
        Map<String, Object> stats = new HashMap<>();
        String sql = "SELECT COUNT(*) AS total, "
                + "SUM(CASE WHEN r.status = 1 THEN 1 ELSE 0 END) AS waiting, "
                + "SUM(CASE WHEN r.status = 2 THEN 1 ELSE 0 END) AS visited, "
                + "SUM(CASE WHEN r.status = 3 THEN 1 ELSE 0 END) AS refunded "
                + "FROM register r JOIN schedule s ON r.schedule_id = s.id WHERE s.work_date = CURDATE()";
        String incomeSql = "SELECT IFNULL(SUM(amount), 0) AS income FROM finance_record WHERE DATE(create_time) = CURDATE()";
        try (Connection conn = DBUtil.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.put("total", rs.getInt("total"));
                    stats.put("waiting", rs.getInt("waiting"));
                    stats.put("visited", rs.getInt("visited"));
                    stats.put("refunded", rs.getInt("refunded"));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(incomeSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.put("income", rs.getBigDecimal("income"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return stats;
    }

    private List<RegisterView> query(String sql, Integer... params) {
        List<RegisterView> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (params != null) {
                for (int i = 0; i < params.length; i++) {
                    ps.setInt(i + 1, params[i]);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private RegisterView mapRow(ResultSet rs) throws SQLException {
        RegisterView v = new RegisterView();
        v.setId(rs.getInt("id"));
        v.setPatientId(rs.getInt("patient_id"));
        v.setPatientNo(rs.getString("patient_no"));
        v.setMedicalNo(rs.getString("medical_no"));
        v.setIsOver(rs.getInt("is_over"));
        v.setRefundReason(rs.getString("refund_reason"));
        v.setRefundTime(rs.getTimestamp("refund_time"));
        v.setRefundOperator(rs.getString("refund_operator"));
        v.setReceiptStatus(rs.getInt("receipt_status"));
        v.setPatientName(rs.getString("patient_name"));
        v.setIdCard(rs.getString("id_card"));
        v.setPhone(rs.getString("phone"));
        v.setScheduleId(rs.getInt("schedule_id"));
        v.setRegFee(rs.getBigDecimal("reg_fee"));
        v.setPayType(rs.getString("pay_type"));
        v.setSettleType(rs.getString("settle_type"));
        v.setStatus(rs.getInt("status"));
        v.setChannel(rs.getString("channel"));
        v.setCreateTime(rs.getTimestamp("create_time"));
        v.setVisitTime(rs.getTimestamp("visit_time"));
        v.setCallTime(rs.getTimestamp("call_time"));
        v.setWorkDate(rs.getDate("work_date"));
        v.setPeriod(rs.getString("period"));
        v.setDoctorName(rs.getString("doctor_name"));
        v.setDoctorTitle(rs.getString("doctor_title"));
        v.setDeptName(rs.getString("dept_name"));
        v.setDiseaseId(rs.getInt("disease_id"));
        v.setDiseaseName(rs.getString("disease_name"));
        v.setTreatFee(rs.getBigDecimal("treat_fee"));
        v.setDiagnosis(rs.getString("diagnosis"));
        v.setInsuranceRatio(rs.getBigDecimal("insurance_ratio"));
        v.setSettleStatus(rs.getInt("settle_status"));
        v.setSettleTime(rs.getTimestamp("settle_time"));
        return v;
    }
}
