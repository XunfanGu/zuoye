package com.clinic.dao;

import com.clinic.model.Schedule;
import com.clinic.util.DBUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ScheduleDao {

    private static final String BASE_SQL =
            "SELECT s.id, s.doctor_id, s.dept_id, s.work_date, s.period, s.total_num, s.remain_num, "
            + "d.name AS doctor_name, d.title AS doctor_title, d.reg_fee, dp.name AS dept_name "
            + "FROM schedule s "
            + "JOIN doctor d ON s.doctor_id = d.id "
            + "JOIN dept dp ON s.dept_id = dp.id ";

    /** 今日仍有号源的排班（自助机/窗口挂号使用） */
    public List<Schedule> findTodayAvailable() {
        return query(BASE_SQL + "WHERE s.work_date = CURDATE() AND s.remain_num > 0 "
                + "ORDER BY s.dept_id, s.doctor_id, s.period", null);
    }

    /** 某医生今日排班（含已满号源） */
    public List<Schedule> findByDoctorToday(int doctorId) {
        return query(BASE_SQL + "WHERE s.work_date = CURDATE() AND s.doctor_id = ? ORDER BY s.period",
                doctorId);
    }

    /** 指定日期仍有号源的排班（患者可提前选择就诊日期） */
    public List<Schedule> findAvailableByDate(Date date) {
        return queryParams(BASE_SQL + "WHERE s.work_date = ? AND s.remain_num > 0 "
                + "ORDER BY s.dept_id, s.doctor_id, s.period", date);
    }

    /** 某医生指定日期排班（含已满号源） */
    public List<Schedule> findByDoctorAndDate(int doctorId, Date date) {
        return queryParams(BASE_SQL + "WHERE s.work_date = ? AND s.doctor_id = ? ORDER BY s.period",
                date, doctorId);
    }

    /** 今日及以后的排班（排班管理页） */
    public List<Schedule> findUpcoming() {
        return query(BASE_SQL + "WHERE s.work_date >= CURDATE() "
                + "ORDER BY s.work_date, s.period, s.dept_id, s.doctor_id", null);
    }

    /** 同科室仍有号源的未来排班（停诊转诊使用） */
    public List<Schedule> findUpcomingByDept(int deptId) {
        return query(BASE_SQL + "WHERE s.work_date >= CURDATE() AND s.remain_num > 0 "
                + "AND s.dept_id = ? ORDER BY s.work_date, s.period, s.doctor_id", deptId);
    }

    public Schedule findById(int id) {
        List<Schedule> list = query(BASE_SQL + "WHERE s.id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 创建排班：插入排班记录，初始剩余号源等于总号源。
     * 同一医生同一天同一时段重复排班由唯一约束拦截。
     */
    public boolean insert(int doctorId, int deptId, Date workDate, String period, int totalNum) {
        String sql = "INSERT INTO schedule (doctor_id, dept_id, work_date, period, total_num, remain_num) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setInt(2, deptId);
            ps.setDate(3, workDate);
            ps.setString(4, period);
            ps.setInt(5, totalNum);
            ps.setInt(6, totalNum);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 追加号源：总号源与剩余号源同步增加，单场最多 200 个。
     */
    public boolean addQuota(int scheduleId, int addNum) {
        String sql = "UPDATE schedule SET total_num = total_num + ?, remain_num = remain_num + ? "
                + "WHERE id = ? AND total_num + ? <= 200 AND ? > 0";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addNum);
            ps.setInt(2, addNum);
            ps.setInt(3, scheduleId);
            ps.setInt(4, addNum);
            ps.setInt(5, addNum);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 取消尚未产生挂号的排班
     */
    public boolean cancelIfUnused(int scheduleId) {
        String sql = "DELETE FROM schedule WHERE id = ? AND remain_num = total_num "
                + "AND NOT EXISTS (SELECT 1 FROM register r WHERE r.schedule_id = schedule.id)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scheduleId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private List<Schedule> queryParams(String sql, Object... params) {
        List<Schedule> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (params != null) {
                for (int i = 0; i < params.length; i++) {
                    if (params[i] instanceof Date) {
                        ps.setDate(i + 1, (Date) params[i]);
                    } else {
                        ps.setInt(i + 1, ((Number) params[i]).intValue());
                    }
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

    private List<Schedule> query(String sql, Integer param) {
        List<Schedule> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setInt(1, param);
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

    private Schedule mapRow(ResultSet rs) throws SQLException {
        Schedule s = new Schedule();
        s.setId(rs.getInt("id"));
        s.setDoctorId(rs.getInt("doctor_id"));
        s.setDeptId(rs.getInt("dept_id"));
        s.setWorkDate(rs.getDate("work_date"));
        s.setPeriod(rs.getString("period"));
        s.setTotalNum(rs.getInt("total_num"));
        s.setRemainNum(rs.getInt("remain_num"));
        s.setDoctorName(rs.getString("doctor_name"));
        s.setDoctorTitle(rs.getString("doctor_title"));
        s.setDeptName(rs.getString("dept_name"));
        s.setRegFee(rs.getBigDecimal("reg_fee"));
        return s;
    }
}
