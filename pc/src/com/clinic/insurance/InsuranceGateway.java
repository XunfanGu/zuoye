package com.clinic.insurance;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * 医保网关抽象：与真实医保平台对接时实现同一接口即可替换模拟实现。
 * 流程：人员核验 -> 预结算（明细上传）-> 正式结算 -> 退费冲正。
 */
public interface InsuranceGateway {

    Person verifyPerson(String idCard) throws InsuranceException;

    PreSettleResult preSettle(PreSettleRequest request) throws InsuranceException;

    SettleResult settle(String preSettleNo) throws InsuranceException;

    RefundResult refund(RefundRequest request) throws InsuranceException;

    /** 参保人信息 */
    class Person {
        public String idCard;
        public String name;
        public String personType;
        public String region;
        public String psnNo;
        public String insuType;
        public String psnType;
        public BigDecimal accountBalance = BigDecimal.ZERO;
        public boolean normal;

        public String getPersonTypeText() {
            return "employee".equals(personType) ? "职工医保" : "居民医保";
        }
    }

    /** 费用明细项 */
    class Item {
        public String code;
        public String name;
        public String category;
        public BigDecimal unitPrice = BigDecimal.ZERO;
        public int quantity = 1;
        public BigDecimal selfRatio = BigDecimal.ZERO;
    }

    class PreSettleRequest {
        public int regId;
        public Person person;
        public List<Item> items = new ArrayList<>();
        public String operator;
    }

    class ItemResult {
        public String code;
        public String name;
        public String category;
        public BigDecimal unitPrice = BigDecimal.ZERO;
        public int quantity = 1;
        public BigDecimal totalAmount = BigDecimal.ZERO;
        public BigDecimal selfRatio = BigDecimal.ZERO;
        public BigDecimal fundPay = BigDecimal.ZERO;
        public BigDecimal selfPay = BigDecimal.ZERO;
    }

    class PreSettleResult {
        public String preSettleNo;
        public String personIdCard;
        public String personType;
        public String region;
        public BigDecimal totalFee = BigDecimal.ZERO;
        public BigDecimal deductible = BigDecimal.ZERO;
        public BigDecimal fundPay = BigDecimal.ZERO;
        public BigDecimal accountPay = BigDecimal.ZERO;
        public BigDecimal cashPay = BigDecimal.ZERO;
        public List<ItemResult> items = new ArrayList<>();
        public String sign;
        public Timestamp expireTime;
        public String requestJson;
        public String responseJson;
    }

    class SettleResult {
        public String preSettleNo;
        public String settleNo;
        public String visitNo;
        public String psnNo;
        public BigDecimal totalFee = BigDecimal.ZERO;
        public BigDecimal fundPay = BigDecimal.ZERO;
        public BigDecimal accountPay = BigDecimal.ZERO;
        public BigDecimal cashPay = BigDecimal.ZERO;
        public Timestamp settleTime;
    }

    class RefundRequest {
        public String settleNo;
        public String visitNo;
        public String psnNo;
        public BigDecimal totalFee = BigDecimal.ZERO;
        public BigDecimal fundPay = BigDecimal.ZERO;
        public BigDecimal accountPay = BigDecimal.ZERO;
        public BigDecimal cashPay = BigDecimal.ZERO;
        public String operator;
    }

    class RefundResult {
        public String refundNo;
        public String settleNo;
        public BigDecimal totalFee = BigDecimal.ZERO;
        public BigDecimal fundPay = BigDecimal.ZERO;
        public BigDecimal accountPay = BigDecimal.ZERO;
        public BigDecimal cashPay = BigDecimal.ZERO;
        public Timestamp refundTime;
    }

    class InsuranceException extends Exception {
        public InsuranceException(String message) {
            super(message);
        }
    }
}
