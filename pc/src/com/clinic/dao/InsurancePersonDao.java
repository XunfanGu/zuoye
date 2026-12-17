package com.clinic.dao;

import com.clinic.model.InsurancePerson;
import com.clinic.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class InsurancePersonDao {

    public InsurancePerson findByIdCard(String idCard) {
        String sql = "SELECT id_card, card_no, voucher_code, name, person_type, region, "
                + "account_balance, status FROM insurance_person WHERE id_card = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idCard);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 按身份证号、医保卡号或电子凭证码解析参保人。
     */
    public InsurancePerson findByCredential(String credential) {
        String sql = "SELECT id_card, card_no, voucher_code, name, person_type, region, "
                + "account_balance, status FROM insurance_person "
                + "WHERE id_card = ? OR card_no = ? OR voucher_code = ? LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, credential);
            ps.setString(2, credential);
            ps.setString(3, credential);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public void insert(InsurancePerson person) throws SQLException {
        String sql = "INSERT INTO insurance_person (id_card, card_no, voucher_code, name, "
                + "person_type, region, account_balance) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, person.getIdCard());
            ps.setString(2, person.getCardNo());
            ps.setString(3, person.getVoucherCode());
            ps.setString(4, person.getName());
            ps.setString(5, person.getPersonType());
            ps.setString(6, person.getRegion());
            ps.setBigDecimal(7, person.getAccountBalance());
            ps.executeUpdate();
        }
    }

    private InsurancePerson mapRow(ResultSet rs) throws SQLException {
        InsurancePerson person = new InsurancePerson();
        person.setIdCard(rs.getString("id_card"));
        person.setCardNo(rs.getString("card_no"));
        person.setVoucherCode(rs.getString("voucher_code"));
        person.setName(rs.getString("name"));
        person.setPersonType(rs.getString("person_type"));
        person.setRegion(rs.getString("region"));
        person.setAccountBalance(rs.getBigDecimal("account_balance"));
        person.setStatus(rs.getInt("status"));
        return person;
    }
}
