package com.clinic.dao;

import com.clinic.model.Dept;
import com.clinic.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 科室管理：支持上级科室层级与启用/停用状态流转。
 */
public class DeptDao {

    private static final String BASE_SQL =
            "SELECT dp.id, dp.parent_id, dp.name, dp.location, dp.status, "
            + "(SELECT COUNT(*) FROM doctor d WHERE d.dept_id = dp.id AND d.status = 1) AS doctor_count "
            + "FROM dept dp ";

    /**
     * 管理端树形列表：包含停用科室，按层级展开。
     */
    public List<Dept> findAll() {
        List<Dept> raw = query(BASE_SQL + "ORDER BY dp.id");
        Map<Integer, Dept> byId = new HashMap<>();
        for (Dept dept : raw) {
            byId.put(dept.getId(), dept);
        }
        for (Dept dept : raw) {
            if (dept.getParentId() != null) {
                Dept parent = byId.get(dept.getParentId());
                dept.setParentName(parent == null ? null : parent.getName());
            }
        }
        List<Dept> roots = new ArrayList<>();
        for (Dept dept : raw) {
            if (dept.getParentId() == null || !byId.containsKey(dept.getParentId())
                    || dept.getParentId() == dept.getId()) {
                roots.add(dept);
            }
        }
        roots.sort(Comparator.comparingInt(Dept::getId));
        List<Dept> ordered = new ArrayList<>();
        Set<Integer> added = new HashSet<>();
        for (Dept root : roots) {
            appendTree(root, 0, byId, ordered, added);
        }
        for (Dept dept : raw) {
            if (!added.contains(dept.getId())) {
                appendTree(dept, 0, byId, ordered, added);
            }
        }
        return ordered;
    }

    /**
     * 仅启用科室，供挂号下拉使用。
     */
    public List<Dept> findActive() {
        List<Dept> list = query(BASE_SQL + "WHERE dp.status = 1 ORDER BY dp.id");
        for (Dept dept : list) {
            dept.setLevel(0);
        }
        return list;
    }

    public Dept findById(int id) {
        List<Dept> list = query(BASE_SQL + "WHERE dp.id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    public boolean insert(String name, String location, Integer parentId) {
        String sql = "INSERT INTO dept (parent_id, name, location, status) VALUES (?, ?, ?, 1)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (parentId == null || parentId <= 0) {
                ps.setNull(1, java.sql.Types.INTEGER);
            } else {
                ps.setInt(1, parentId);
            }
            ps.setString(2, name);
            ps.setString(3, location);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean setStatus(int id, int status) {
        String sql = "UPDATE dept SET status = ? WHERE id = ?";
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

    private void appendTree(Dept dept, int level, Map<Integer, Dept> byId,
                            List<Dept> ordered, Set<Integer> added) {
        if (dept == null || added.contains(dept.getId())) {
            return;
        }
        dept.setLevel(level);
        ordered.add(dept);
        added.add(dept.getId());
        List<Dept> children = new ArrayList<>();
        for (Dept candidate : byId.values()) {
            if (candidate.getParentId() != null && candidate.getParentId() == dept.getId()
                    && !added.contains(candidate.getId())) {
                children.add(candidate);
            }
        }
        children.sort(Comparator.comparingInt(Dept::getId));
        for (Dept child : children) {
            appendTree(child, level + 1, byId, ordered, added);
        }
    }

    private List<Dept> query(String sql, Integer... params) {
        List<Dept> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (params != null) {
                for (int i = 0; i < params.length; i++) {
                    ps.setInt(i + 1, params[i]);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Dept dept = new Dept();
                    dept.setId(rs.getInt("id"));
                    int parentId = rs.getInt("parent_id");
                    dept.setParentId(rs.wasNull() ? null : parentId);
                    dept.setName(rs.getString("name"));
                    dept.setLocation(rs.getString("location"));
                    dept.setStatus(rs.getInt("status"));
                    dept.setDoctorCount(rs.getInt("doctor_count"));
                    list.add(dept);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
}
