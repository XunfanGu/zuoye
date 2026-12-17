package com.clinic.dao;

import com.clinic.model.Doctor;
import com.clinic.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DoctorDao {

    private static final String BASE_SQL =
            "SELECT d.id, d.name, d.dept_id, dp.name AS dept_name, d.title, d.reg_fee, d.status "
            + "FROM doctor d JOIN dept dp ON d.dept_id = dp.id ";

    public List<Doctor> findAll() {
        return query(BASE_SQL + "WHERE d.status = 1 ORDER BY d.dept_id, d.id");
    }

    /** 管理端：包含停诊医生 */
    public List<Doctor> findAllForAdmin() {
        return query(BASE_SQL + "ORDER BY d.status DESC, d.dept_id, d.id");
    }

    public Doctor findById(int id) {
        List<Doctor> list = query(BASE_SQL + "WHERE d.id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Doctor> findByDept(int deptId) {
        return query(BASE_SQL + "WHERE d.status = 1 AND d.dept_id = ? ORDER BY d.id", deptId);
    }

    /**
     * 新增医生，返回医生 ID；失败返回 0
     */
    public int insert(String name, int deptId, String title, BigDecimal regFee) {
        String sql = "INSERT INTO doctor (name, dept_id, title, reg_fee, status) VALUES (?, ?, ?, ?, 1)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setInt(2, deptId);
            ps.setString(3, title);
            ps.setBigDecimal(4, regFee);
            if (ps.executeUpdate() == 0) {
                return 0;
            }
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public boolean setStatus(int id, int status) {
        String sql = "UPDATE doctor SET status = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, status);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private List<Doctor> query(String sql, Integer... params) {
        List<Doctor> list = new ArrayList<>();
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

    private Doctor mapRow(ResultSet rs) throws java.sql.SQLException {
        Doctor doctor = new Doctor();
        doctor.setId(rs.getInt("id"));
        doctor.setName(rs.getString("name"));
        doctor.setDeptId(rs.getInt("dept_id"));
        doctor.setDeptName(rs.getString("dept_name"));
        doctor.setTitle(rs.getString("title"));
        doctor.setRegFee(rs.getBigDecimal("reg_fee"));
        doctor.setStatus(rs.getInt("status"));
        return doctor;
    }
}
