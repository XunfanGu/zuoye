package com.clinic.dao;

import com.clinic.model.ScheduleRule;
import com.clinic.util.DBUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 排班周期规则：按星期与时段批量生成医生未来排班。
 */
public class ScheduleRuleDao {

    private static final String BASE_SQL =
            "SELECT r.id, r.doctor_id, r.dept_id, r.weekdays, r.period, r.total_num, "
            + "r.start_date, r.end_date, r.status, r.create_time, "
            + "d.name AS doctor_name, dp.name AS dept_name "
            + "FROM schedule_rule r "
            + "JOIN doctor d ON r.doctor_id = d.id "
            + "JOIN dept dp ON r.dept_id = dp.id ";

    public List<ScheduleRule> findAll() {
        List<ScheduleRule> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SQL + "ORDER BY r.status DESC, r.id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public ScheduleRule findById(int id) {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SQL + "WHERE r.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 新增规则并返回规则 ID，失败返回 -1。
     */
    public int insert(ScheduleRule rule) {
        String sql = "INSERT INTO schedule_rule (doctor_id, dept_id, weekdays, period, total_num, "
                + "start_date, end_date, status) VALUES (?, ?, ?, ?, ?, ?, ?, 1)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, rule.getDoctorId());
            ps.setInt(2, rule.getDeptId());
            ps.setString(3, rule.getWeekdays());
            ps.setString(4, rule.getPeriod());
            ps.setInt(5, rule.getTotalNum());
            ps.setDate(6, rule.getStartDate());
            ps.setDate(7, rule.getEndDate());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    public boolean setStatus(int id, int status) {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE schedule_rule SET status = ? WHERE id = ?")) {
            ps.setInt(1, status);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean delete(int id) {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM schedule_rule WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 执行单条规则，返回新增排班数量。
     * -1 规则不存在；-2 日期范围不合法；-3 规则已停用。
     */
    public int generate(int ruleId) {
        ScheduleRule rule = findById(ruleId);
        if (rule == null) {
            return -1;
        }
        if (rule.getStatus() != 1) {
            return -3;
        }
        return generateForRule(rule);
    }

    /**
     * 执行全部启用规则，返回新增排班总数。
     */
    public int generateAll() {
        int total = 0;
        for (ScheduleRule rule : findAll()) {
            if (rule.getStatus() == 1) {
                int generated = generateForRule(rule);
                if (generated > 0) {
                    total += generated;
                }
            }
        }
        return total;
    }

    private int generateForRule(ScheduleRule rule) {
        if (rule.getStartDate() == null || rule.getEndDate() == null
                || rule.getEndDate().before(rule.getStartDate())) {
            return -2;
        }
        Set<Integer> weekdays = parseWeekdays(rule.getWeekdays());
        if (weekdays.isEmpty()) {
            return -2;
        }
        List<String> periods = new ArrayList<>();
        if ("ALL".equals(rule.getPeriod())) {
            periods.add("AM");
            periods.add("PM");
        } else if ("AM".equals(rule.getPeriod()) || "PM".equals(rule.getPeriod())) {
            periods.add(rule.getPeriod());
        } else {
            return -2;
        }

        LocalDate today = LocalDate.now();
        LocalDate cursor = rule.getStartDate().toLocalDate();
        if (cursor.isBefore(today)) {
            cursor = today;
        }
        LocalDate end = rule.getEndDate().toLocalDate();
        String sql = "INSERT IGNORE INTO schedule (doctor_id, dept_id, work_date, period, total_num, remain_num) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        int generated = 0;
        int scannedDays = 0;
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            while (!cursor.isAfter(end) && scannedDays < 366) {
                scannedDays++;
                if (weekdays.contains(cursor.getDayOfWeek().getValue())) {
                    for (String period : periods) {
                        ps.setInt(1, rule.getDoctorId());
                        ps.setInt(2, rule.getDeptId());
                        ps.setDate(3, Date.valueOf(cursor));
                        ps.setString(4, period);
                        ps.setInt(5, rule.getTotalNum());
                        ps.setInt(6, rule.getTotalNum());
                        generated += ps.executeUpdate();
                    }
                }
                cursor = cursor.plusDays(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
        return generated;
    }

    private Set<Integer> parseWeekdays(String value) {
        Set<Integer> set = new HashSet<>();
        if (value == null) {
            return set;
        }
        for (String part : value.split(",")) {
            try {
                int day = Integer.parseInt(part.trim());
                if (day >= 1 && day <= 7) {
                    set.add(day);
                }
            } catch (Exception ignored) {
                // 忽略非法星期值
            }
        }
        return set;
    }

    private ScheduleRule mapRow(ResultSet rs) throws SQLException {
        ScheduleRule rule = new ScheduleRule();
        rule.setId(rs.getInt("id"));
        rule.setDoctorId(rs.getInt("doctor_id"));
        rule.setDeptId(rs.getInt("dept_id"));
        rule.setDoctorName(rs.getString("doctor_name"));
        rule.setDeptName(rs.getString("dept_name"));
        rule.setWeekdays(rs.getString("weekdays"));
        rule.setPeriod(rs.getString("period"));
        rule.setTotalNum(rs.getInt("total_num"));
        rule.setStartDate(rs.getDate("start_date"));
        rule.setEndDate(rs.getDate("end_date"));
        rule.setStatus(rs.getInt("status"));
        rule.setCreateTime(rs.getTimestamp("create_time"));
        return rule;
    }
}
