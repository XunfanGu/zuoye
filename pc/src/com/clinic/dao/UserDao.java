package com.clinic.dao;

import com.clinic.model.User;
import com.clinic.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class UserDao {

    private static final String BASE_SQL =
            "SELECT u.id, u.username, u.real_name, u.role, u.doctor_id, u.status, "
            + "d.name AS doctor_name "
            + "FROM sys_user u LEFT JOIN doctor d ON u.doctor_id = d.id ";

    public User login(String username, String password) {
        String sql = BASE_SQL + "WHERE u.username = ? AND u.password = ? AND u.status = 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        String sql = BASE_SQL + "ORDER BY u.role, u.id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean insert(String username, String password, String realName, String role, Integer doctorId) {
        String sql = "INSERT INTO sys_user (username, password, real_name, role, doctor_id, status) "
                + "VALUES (?, ?, ?, ?, ?, 1)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ps.setString(3, realName);
            ps.setString(4, role);
            if (doctorId == null) {
                ps.setNull(5, java.sql.Types.INTEGER);
            } else {
                ps.setInt(5, doctorId);
            }
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean existsUsername(String username) {
        String sql = "SELECT 1 FROM sys_user WHERE username = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return true;
        }
    }

    public boolean resetPassword(int id, String password) {
        String sql = "UPDATE sys_user SET password = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, password);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean setStatus(int id, int status) {
        String sql = "UPDATE sys_user SET status = ? WHERE id = ?";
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

    private User mapRow(ResultSet rs) throws Exception {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setRealName(rs.getString("real_name"));
        user.setRole(rs.getString("role"));
        int doctorId = rs.getInt("doctor_id");
        user.setDoctorId(rs.wasNull() ? null : doctorId);
        user.setStatus(rs.getInt("status"));
        user.setDoctorName(rs.getString("doctor_name"));
        return user;
    }
}
