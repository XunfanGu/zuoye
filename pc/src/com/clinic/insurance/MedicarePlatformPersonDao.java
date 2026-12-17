package com.clinic.insurance;

import com.clinic.model.InsurancePerson;
import com.clinic.util.IdCardResolver;

import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Properties;

/**
 * 模拟医保平台人员库同步：静默建档后把参保人写入 cloud-api-server 的 fsi_psninfo，
 * 使新病人能够通过 1101 人员核验并完成医保结算。
 */
public class MedicarePlatformPersonDao {

    private static final String INSERT_SQL = "INSERT INTO fsi_psninfo "
            + "(certno, psn_no, gend, exp_content, brdy, naty, psn_cert_type, psn_name, "
            + "psn_mgtcode, insuplc_admdvs, psn_insu_date, cvlserv_flag, balc, emp_name, "
            + "psn_type, psn_insu_stas, insutype) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE gend = VALUES(gend), brdy = VALUES(brdy), "
            + "psn_name = VALUES(psn_name), insuplc_admdvs = VALUES(insuplc_admdvs), "
            + "balc = VALUES(balc), emp_name = VALUES(emp_name), psn_type = VALUES(psn_type), "
            + "psn_insu_stas = VALUES(psn_insu_stas), insutype = VALUES(insutype)";

    private final String url;
    private final String username;
    private final String password;
    private final String empName;

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("MySQL 驱动加载失败: " + e.getMessage());
        }
    }

    public MedicarePlatformPersonDao() {
        Properties properties = new Properties();
        try (InputStream in = getClass().getClassLoader()
                .getResourceAsStream("insurance.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.url = properties.getProperty("insurance.db.url", "").trim();
        this.username = properties.getProperty("insurance.db.username", "root").trim();
        this.password = properties.getProperty("insurance.db.password", "").trim();
        this.empName = properties.getProperty("insurance.institution.name", "安康诊所").trim();
    }

    public boolean isEnabled() {
        return !url.isEmpty();
    }

    /**
     * 新增或更新模拟医保平台参保人。平台未配置或身份证格式不合法时直接跳过。
     */
    public void upsert(InsurancePerson person) throws SQLException {
        if (!isEnabled() || person == null || !IdCardResolver.isFormatValid(person.getIdCard())) {
            return;
        }
        String idCard = person.getIdCard();
        boolean employee = "employee".equals(person.getPersonType());
        BigDecimal balance = person.getAccountBalance() == null
                ? BigDecimal.ZERO : person.getAccountBalance();

        try (Connection conn = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
            ps.setString(1, idCard);
            ps.setString(2, "MI" + idCard);
            ps.setString(3, genderCode(idCard));
            ps.setString(4, "");
            ps.setString(5, birthDate(idCard));
            ps.setString(6, "01");
            ps.setString(7, "01");
            ps.setString(8, person.getName() == null ? "" : person.getName());
            ps.setString(9, "");
            ps.setString(10, idCard.substring(0, 6));
            ps.setString(11, LocalDate.now().toString());
            ps.setString(12, "0");
            ps.setString(13, balance.toPlainString());
            ps.setString(14, empName);
            ps.setString(15, employee ? "1101" : "1201");
            ps.setString(16, person.getStatus() == 0 ? "0" : "1");
            ps.setString(17, employee ? "310" : "390");
            ps.executeUpdate();
        }
    }

    private String genderCode(String idCard) {
        return "男".equals(IdCardResolver.resolveGender(idCard)) ? "1" : "2";
    }

    private String birthDate(String idCard) {
        return idCard.substring(6, 10) + "-" + idCard.substring(10, 12)
                + "-" + idCard.substring(12, 14);
    }
}
