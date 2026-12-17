package com.clinic.dao;

import com.clinic.model.Disease;
import com.clinic.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DiseaseDao {

    private static final String BASE_SQL =
            "SELECT d.id, d.name, d.dept_id, dp.name AS dept_name, d.treat_fee, d.insurance_ratio, "
            + "d.description, d.status, ic.item_code AS mi_item_code, ic.item_name AS mi_item_name, "
            + "ic.category AS mi_category, ic.self_ratio AS mi_self_ratio "
            + "FROM disease d JOIN dept dp ON d.dept_id = dp.id "
            + "LEFT JOIN insurance_catalog ic ON ic.disease_id = d.id ";

    public List<Disease> findAll() {
        return query(BASE_SQL + "WHERE d.status = 1 ORDER BY d.dept_id, d.id");
    }

    /** 管理端：包含停用病种 */
    public List<Disease> findAllForAdmin() {
        return query(BASE_SQL + "ORDER BY d.status DESC, d.dept_id, d.id");
    }

    public List<Disease> findByDept(int deptId) {
        return query(BASE_SQL + "WHERE d.status = 1 AND d.dept_id = ? ORDER BY d.id", deptId);
    }

    /**
     * 医生接诊专用：只返回病种编号与名称，不返回诊疗费、报销比例
     */
    public List<Disease> findByDeptForConsult(int deptId) {
        return queryBrief("WHERE d.status = 1 AND d.dept_id = ? ORDER BY d.id", deptId);
    }

    public List<Disease> findAllForConsult() {
        return queryBrief("WHERE d.status = 1 ORDER BY d.dept_id, d.id");
    }

    public Disease findById(int id) {
        List<Disease> list = query(BASE_SQL + "WHERE d.id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 新增病种并同步维护医保目录对照，保证医生接诊后可直接医保结算。
     */
    public boolean insert(String name, int deptId, BigDecimal treatFee, BigDecimal ratio,
                          String description, String itemCode, String itemName,
                          String category, BigDecimal selfRatio) {
        String diseaseSql = "INSERT INTO disease (name, dept_id, treat_fee, insurance_ratio, description, status) "
                + "VALUES (?, ?, ?, ?, ?, 1)";
        String catalogSql = "INSERT INTO insurance_catalog "
                + "(disease_id, item_code, item_name, category, self_ratio) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int diseaseId;
                try (PreparedStatement ps = conn.prepareStatement(diseaseSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, name);
                    ps.setInt(2, deptId);
                    ps.setBigDecimal(3, treatFee);
                    ps.setBigDecimal(4, ratio);
                    ps.setString(5, description);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        diseaseId = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(catalogSql)) {
                    ps.setInt(1, diseaseId);
                    ps.setString(2, itemCode);
                    ps.setString(3, itemName == null || itemName.isEmpty() ? name : itemName);
                    ps.setString(4, category);
                    ps.setBigDecimal(5, selfRatio);
                    ps.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean update(int id, String name, BigDecimal treatFee, BigDecimal ratio,
                          String description, String itemCode, String itemName,
                          String category, BigDecimal selfRatio) {
        String diseaseSql = "UPDATE disease SET name = ?, treat_fee = ?, insurance_ratio = ?, "
                + "description = ? WHERE id = ?";
        String catalogUpdateSql = "UPDATE insurance_catalog SET item_code = ?, item_name = ?, "
                + "category = ?, self_ratio = ? WHERE disease_id = ?";
        String catalogInsertSql = "INSERT INTO insurance_catalog "
                + "(disease_id, item_code, item_name, category, self_ratio) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(diseaseSql)) {
                    ps.setString(1, name);
                    ps.setBigDecimal(2, treatFee);
                    ps.setBigDecimal(3, ratio);
                    ps.setString(4, description);
                    ps.setInt(5, id);
                    ps.executeUpdate();
                }
                int rows;
                try (PreparedStatement ps = conn.prepareStatement(catalogUpdateSql)) {
                    ps.setString(1, itemCode);
                    ps.setString(2, itemName);
                    ps.setString(3, category);
                    ps.setBigDecimal(4, selfRatio);
                    ps.setInt(5, id);
                    rows = ps.executeUpdate();
                }
                if (rows == 0) {
                    try (PreparedStatement ps = conn.prepareStatement(catalogInsertSql)) {
                        ps.setInt(1, id);
                        ps.setString(2, itemCode);
                        ps.setString(3, itemName);
                        ps.setString(4, category);
                        ps.setBigDecimal(5, selfRatio);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean setStatus(int id, int status) {
        String sql = "UPDATE disease SET status = ? WHERE id = ?";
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

    private List<Disease> queryBrief(String where, Integer... params) {
        List<Disease> list = new ArrayList<>();
        String sql = "SELECT d.id, d.name, d.dept_id, dp.name AS dept_name "
                + "FROM disease d JOIN dept dp ON d.dept_id = dp.id " + where;
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (params != null) {
                for (int i = 0; i < params.length; i++) {
                    ps.setInt(i + 1, params[i]);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Disease d = new Disease();
                    d.setId(rs.getInt("id"));
                    d.setName(rs.getString("name"));
                    d.setDeptId(rs.getInt("dept_id"));
                    d.setDeptName(rs.getString("dept_name"));
                    list.add(d);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private List<Disease> query(String sql, Integer... params) {
        List<Disease> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (params != null) {
                for (int i = 0; i < params.length; i++) {
                    ps.setInt(i + 1, params[i]);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Disease d = new Disease();
                    d.setId(rs.getInt("id"));
                    d.setName(rs.getString("name"));
                    d.setDeptId(rs.getInt("dept_id"));
                    d.setDeptName(rs.getString("dept_name"));
                    d.setTreatFee(rs.getBigDecimal("treat_fee"));
                    d.setInsuranceRatio(rs.getBigDecimal("insurance_ratio"));
                    d.setDescription(rs.getString("description"));
                    d.setStatus(rs.getInt("status"));
                    d.setMiItemCode(rs.getString("mi_item_code"));
                    d.setMiItemName(rs.getString("mi_item_name"));
                    d.setMiCategory(rs.getString("mi_category"));
                    d.setMiSelfRatio(rs.getBigDecimal("mi_self_ratio"));
                    list.add(d);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
}
