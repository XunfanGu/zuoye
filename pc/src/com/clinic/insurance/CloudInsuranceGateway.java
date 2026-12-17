package com.clinic.insurance;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 云医保模拟平台网关：对接 cloud-api-server 开源模拟医保系统。
 * 流程：9001 签到 -> 1101 人员核验 -> 2101 预结算 -> 2102 正式结算 -> 2103 退费冲正。
 */
public class CloudInsuranceGateway implements InsuranceGateway {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final String baseUrl;
    private final String institutionCode;
    private final String institutionName;
    private final String operatorCode;
    private final String operatorName;
    private final String mdtrtArea;
    private final String insuplcArea;
    private final String signIp;
    private final String signMac;
    private final int timeoutSeconds;
    private final int preMinutes;

    private final Map<String, Pending> pending = new ConcurrentHashMap<>();
    private volatile String signNo;

    public CloudInsuranceGateway(Properties properties) {
        this.baseUrl = trimEnd(properties.getProperty("insurance.base-url", "http://localhost:9090/fsi/api"));
        this.institutionCode = properties.getProperty("insurance.institution.code", "H11010500001").trim();
        this.institutionName = properties.getProperty("insurance.institution.name", "安康诊所").trim();
        this.operatorCode = properties.getProperty("insurance.operator.code", "OP001").trim();
        this.operatorName = properties.getProperty("insurance.operator.name", "收费员").trim();
        this.mdtrtArea = properties.getProperty("insurance.mdtrtarea.admvs", "110000").trim();
        this.insuplcArea = properties.getProperty("insurance.insuplc.admvs", this.mdtrtArea).trim();
        this.signIp = properties.getProperty("insurance.signin.ip", "127.0.0.1").trim();
        this.signMac = properties.getProperty("insurance.signin.mac", "00-00-00-00-00-00").trim();
        this.timeoutSeconds = Integer.parseInt(properties.getProperty("insurance.http.timeout.seconds", "20"));
        this.preMinutes = Integer.parseInt(properties.getProperty("insurance.pre_settle.minutes", "10"));
    }

    @Override
    public Person verifyPerson(String idCard) throws InsuranceException {
        if (isBlank(idCard)) {
            throw new InsuranceException("患者身份证号为空，无法进行医保核验");
        }
        JsonObject response = call("1101", "fsiPsnInfoService/queryPsnInfo", input -> {
            JsonObject data = new JsonObject();
            data.addProperty("mdtrt_cert_no", idCard);
            data.addProperty("mdtrt_cert_type", "01");
            data.addProperty("card_sn", "");
            data.addProperty("certno", idCard);
            data.addProperty("psn_cert_type", "01");
            data.addProperty("psn_name", "");
            data.addProperty("begntime", "");
            data.addProperty("cardBool", 0);
            input.add("data", data);
        });

        JsonObject output = object(response, "output");
        JsonObject base = output == null ? null : object(output, "baseinfo");
        JsonArray insuinfo = output == null ? null : array(output, "insuinfo");
        if (base == null || insuinfo == null || insuinfo.size() == 0) {
            throw new InsuranceException("未查询到该患者的参保信息，不能进行医保结算");
        }
        JsonObject insu = insuinfo.get(0).getAsJsonObject();

        Person person = new Person();
        person.idCard = text(base, "certno", idCard);
        person.name = text(base, "psn_name", "");
        person.psnNo = text(base, "psn_no", "");
        person.insuType = text(insu, "insutype", "");
        person.psnType = text(insu, "psn_type", "");
        person.personType = isResident(person.insuType) ? "resident" : "employee";
        person.region = text(insu, "insuplc_admdvs", "");
        person.accountBalance = decimal(insu, "balc");
        person.normal = !"0".equals(text(insu, "psn_insu_stas", "1"));
        if (!person.normal) {
            throw new InsuranceException("参保状态异常，请联系参保地医保经办机构");
        }
        return person;
    }

    @Override
    public PreSettleResult preSettle(PreSettleRequest request) throws InsuranceException {
        if (request == null || request.person == null || request.items.isEmpty()) {
            throw new InsuranceException("预结算请求参数不完整");
        }
        if (isBlank(request.person.psnNo)) {
            throw new InsuranceException("未获取到参保人员编号，请重新核验参保信息");
        }
        JsonObject input = buildDrugInput(request);
        JsonObject response = call("2101", "fsiDrugStoreService/drugstoreSettleAccountsPre",
                target -> copy(input, target));
        JsonObject setlinfo = outputObject(response);
        if (setlinfo == null) {
            throw new InsuranceException("医保平台未返回预结算结果");
        }

        PreSettleResult result = new PreSettleResult();
        result.preSettleNo = text(setlinfo, "mdtrt_id", "");
        if (result.preSettleNo.isEmpty()) {
            result.preSettleNo = "PRE" + System.currentTimeMillis();
        }
        result.personIdCard = request.person.idCard;
        result.personType = request.person.personType;
        result.region = request.person.region;
        result.totalFee = decimal(setlinfo, "medfee_sumamt");
        result.deductible = decimal(setlinfo, "act_pay_dedc");
        result.fundPay = decimal(setlinfo, "fund_pay_sumamt");
        result.accountPay = decimal(setlinfo, "acct_pay");
        result.cashPay = decimal(setlinfo, "psn_cash_pay");
        result.expireTime = new Timestamp(System.currentTimeMillis() + preMinutes * 60_000L);
        result.requestJson = input.toString();
        result.responseJson = response.toString();
        result.sign = sign(result.requestJson + "|" + result.preSettleNo + "|"
                + result.totalFee + "|" + result.fundPay);
        result.items = allocateItems(request.items, result.fundPay);
        pending.put(result.preSettleNo, new Pending(input, result.expireTime));
        return result;
    }

    @Override
    public SettleResult settle(String preSettleNo) throws InsuranceException {
        Pending p = pending.get(preSettleNo);
        if (p == null) {
            throw new InsuranceException("预结算流水不存在或已失效，请重新预结算");
        }
        if (p.expireTime.before(new Timestamp(System.currentTimeMillis()))) {
            pending.remove(preSettleNo);
            throw new InsuranceException("预结算已超过有效期，请重新预结算");
        }
        JsonObject response = call("2102", "fsiDrugStoreService/drugstoreSettleAccounts",
                target -> copy(p.input, target));
        JsonObject setlinfo = outputObject(response);
        if (setlinfo == null) {
            throw new InsuranceException("医保平台未返回结算结果");
        }

        SettleResult result = new SettleResult();
        result.preSettleNo = preSettleNo;
        result.settleNo = text(setlinfo, "setl_id", "");
        if (result.settleNo.isEmpty()) {
            result.settleNo = "MI" + System.currentTimeMillis();
        }
        result.visitNo = text(setlinfo, "mdtrt_id", "");
        result.psnNo = text(setlinfo, "psn_no", "");
        result.totalFee = decimal(setlinfo, "medfee_sumamt");
        result.fundPay = decimal(setlinfo, "fund_pay_sumamt");
        result.accountPay = decimal(setlinfo, "acct_pay");
        result.cashPay = decimal(setlinfo, "psn_cash_pay");
        result.settleTime = new Timestamp(System.currentTimeMillis());
        pending.remove(preSettleNo);
        return result;
    }

    @Override
    public RefundResult refund(RefundRequest request) throws InsuranceException {
        if (request == null || isBlank(request.settleNo) || isBlank(request.visitNo)
                || isBlank(request.psnNo)) {
            throw new InsuranceException("退费冲正缺少医保结算单号或就诊信息");
        }
        JsonObject response = call("2103", "fsiDrugStoreService/drugstoreSettleRevoke", input -> {
            JsonObject data = new JsonObject();
            data.addProperty("setl_id", request.settleNo);
            data.addProperty("mdtrt_id", request.visitNo);
            data.addProperty("psn_no", request.psnNo);
            input.add("data", data);
        });
        JsonObject setlinfo = outputObject(response);

        RefundResult result = new RefundResult();
        result.refundNo = setlinfo == null ? "" : text(setlinfo, "setl_id", "");
        if (result.refundNo.isEmpty()) {
            result.refundNo = "RF" + System.currentTimeMillis();
        }
        result.settleNo = request.settleNo;
        result.totalFee = request.totalFee;
        result.fundPay = request.fundPay;
        result.accountPay = request.accountPay;
        result.cashPay = request.cashPay;
        result.refundTime = new Timestamp(System.currentTimeMillis());
        return result;
    }

    private JsonObject buildDrugInput(PreSettleRequest request) {
        BigDecimal total = BigDecimal.ZERO;
        for (Item item : request.items) {
            total = total.add(item.unitPrice.multiply(new BigDecimal(item.quantity)));
        }
        Item first = request.items.get(0);
        String now = LocalDateTime.now().format(DATE_TIME);

        JsonObject druginfo = new JsonObject();
        druginfo.addProperty("mdtrt_cert_type", "01");
        druginfo.addProperty("mdtrt_cert_no", request.person.idCard);
        druginfo.addProperty("dise_codg", nullToEmpty(first.code));
        druginfo.addProperty("dise_name", nullToEmpty(first.name));
        druginfo.addProperty("medfee_sumamt", total.setScale(2, RoundingMode.HALF_UP));
        druginfo.addProperty("insutype", nullToEmpty(request.person.insuType));
        druginfo.addProperty("acct_used_flag", "1");
        druginfo.addProperty("psn_no", request.person.psnNo);
        druginfo.addProperty("med_type", "11");
        druginfo.addProperty("begntime", now);
        druginfo.addProperty("minpacunt_drug_trac_cnt", 0);
        druginfo.addProperty("mcs_trac_cnt", 0);

        JsonArray details = new JsonArray();
        int seq = 1;
        for (Item item : request.items) {
            BigDecimal amount = item.unitPrice.multiply(new BigDecimal(item.quantity))
                    .setScale(2, RoundingMode.HALF_UP);
            JsonObject detail = new JsonObject();
            detail.addProperty("chrgitm_lv", chargeLevel(item.category));
            detail.addProperty("feedetl_sn", String.valueOf(seq++));
            detail.addProperty("rxno", "");
            detail.addProperty("rx_circ_flag", "0");
            detail.addProperty("fee_ocur_time", now);
            detail.addProperty("med_list_codg", nullToEmpty(item.code));
            detail.addProperty("medins_list_codg", nullToEmpty(item.code));
            detail.addProperty("det_item_fee_sumamt", amount);
            detail.addProperty("cnt", item.quantity);
            detail.addProperty("pric", item.unitPrice.setScale(2, RoundingMode.HALF_UP));
            detail.addProperty("sin_dos_dscr", 0);
            detail.addProperty("used_frqu_dscr", "");
            detail.addProperty("medc_way_dscr", "");
            detail.addProperty("bilg_dr_codg", "");
            detail.addProperty("bilg_dr_name", "");
            detail.addProperty("tcmdrug_used_way", "");
            detail.addProperty("prd_days", 0);
            details.add(detail);
        }

        JsonObject input = new JsonObject();
        input.add("druginfo", druginfo);
        input.add("drugdetail", details);
        return input;
    }

    private JsonObject call(String infno, String path, Consumer<JsonObject> inputBuilder)
            throws InsuranceException {
        ensureSignedIn();
        try {
            return post(path, buildBody(infno, inputBuilder));
        } catch (InsuranceException e) {
            String message = e.getMessage() == null ? "" : e.getMessage();
            if (message.contains("签到")) {
                signNo = null;
                ensureSignedIn();
                return post(path, buildBody(infno, inputBuilder));
            }
            throw e;
        }
    }

    private JsonObject buildBody(String infno, Consumer<JsonObject> inputBuilder) {
        JsonObject body = header(infno);
        JsonObject input = new JsonObject();
        inputBuilder.accept(input);
        body.add("Input", input);
        return body;
    }

    private JsonObject header(String infno) {
        JsonObject header = new JsonObject();
        header.addProperty("infno", infno);
        header.addProperty("msgid", messageId());
        header.addProperty("inf_time", LocalDateTime.now().format(DATE_TIME));
        header.addProperty("info", "");
        header.addProperty("opter_type", "1");
        header.addProperty("opter", operatorCode);
        header.addProperty("opter_name", operatorName);
        header.addProperty("mdtrtarea_admvs", mdtrtArea);
        header.addProperty("insuplc_admdvs", insuplcArea);
        header.addProperty("fixmedins_code", institutionCode);
        header.addProperty("fixmedins_name", institutionName);
        header.addProperty("sign_no", signNo == null ? "" : signNo);
        header.addProperty("infver", "V1.0");
        return header;
    }

    private synchronized void ensureSignedIn() throws InsuranceException {
        if (signNo != null) {
            return;
        }
        JsonObject input = new JsonObject();
        JsonObject signIn = new JsonObject();
        signIn.addProperty("ip", signIp);
        signIn.addProperty("mac", signMac);
        signIn.addProperty("opter_no", operatorCode);
        input.add("signIn", signIn);

        JsonObject response = post("signInSignOutService/signIn", buildBody("9001", target -> copy(input, target)));
        JsonObject output = object(response, "output");
        JsonObject signinoutb = output == null ? null : object(output, "signinoutb");
        String value = signinoutb == null ? "" : text(signinoutb, "sign_no", "");
        if (value.isEmpty()) {
            throw new InsuranceException("医保平台签到失败，请检查模拟医保服务配置");
        }
        signNo = value;
    }

    private JsonObject post(String path, JsonObject body) throws InsuranceException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/" + path))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();
        String responseBody;
        try {
            HttpResponse<String> response = http.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new InsuranceException("医保平台接口请求失败（HTTP " + response.statusCode() + "）");
            }
            responseBody = response.body();
        } catch (InsuranceException e) {
            throw e;
        } catch (Exception e) {
            throw new InsuranceException("无法连接模拟医保平台，请确认医保服务已启动（" + baseUrl + "）");
        }

        JsonObject json;
        try {
            json = JsonParser.parseString(responseBody).getAsJsonObject();
        } catch (Exception e) {
            throw new InsuranceException("医保平台返回报文格式异常");
        }
        int infcode = intValue(json, "infcode");
        if (infcode != 0) {
            throw new InsuranceException(cleanError(text(json, "err_msg", "")));
        }
        return json;
    }

    private String cleanError(String message) {
        String text = message == null ? "" : message.trim();
        if (text.isEmpty()) {
            return "医保平台返回未知错误";
        }
        if (text.startsWith("[")) {
            int end = text.indexOf(']');
            if (end > 0) {
                text = text.substring(end + 1);
            }
        }
        int content = text.indexOf("错误内容：");
        if (content >= 0) {
            text = text.substring(content + 5);
        }
        int source = text.indexOf("异常来源：");
        if (source > 0) {
            text = text.substring(0, source);
        }
        text = text.trim();
        if (text.contains("查询到的人员信息总数为：0") || text.contains("查询人员信息表失败")) {
            return "未查询到该患者的参保信息，不能进行医保结算";
        }
        return text;
    }

    private List<ItemResult> allocateItems(List<Item> items, BigDecimal fundPay) {
        List<ItemResult> list = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal coveredTotal = BigDecimal.ZERO;
        for (Item item : items) {
            BigDecimal amount = item.unitPrice.multiply(new BigDecimal(item.quantity));
            total = total.add(amount);
            coveredTotal = coveredTotal.add(amount.subtract(amount.multiply(item.selfRatio)));
        }
        boolean byAmount = coveredTotal.signum() == 0;
        BigDecimal weightTotal = byAmount ? total : coveredTotal;
        BigDecimal remaining = fundPay;
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            BigDecimal amount = item.unitPrice.multiply(new BigDecimal(item.quantity))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal covered = amount.subtract(amount.multiply(item.selfRatio));
            BigDecimal itemFund;
            if (i == items.size() - 1) {
                itemFund = remaining;
            } else {
                BigDecimal weight = byAmount ? amount : covered;
                itemFund = weightTotal.signum() == 0 ? BigDecimal.ZERO
                        : fundPay.multiply(weight).divide(weightTotal, 2, RoundingMode.HALF_UP);
                if (itemFund.compareTo(remaining) > 0) {
                    itemFund = remaining;
                }
                remaining = remaining.subtract(itemFund);
            }
            ItemResult result = new ItemResult();
            result.code = item.code;
            result.name = item.name;
            result.category = item.category;
            result.unitPrice = item.unitPrice;
            result.quantity = item.quantity;
            result.totalAmount = amount;
            result.selfRatio = item.selfRatio;
            result.fundPay = itemFund.setScale(2, RoundingMode.HALF_UP);
            result.selfPay = amount.subtract(result.fundPay).setScale(2, RoundingMode.HALF_UP);
            list.add(result);
        }
        return list;
    }

    private String sign(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((institutionCode + payload).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static JsonObject outputObject(JsonObject response) {
        JsonObject output = object(response, "output");
        return output == null ? null : object(output, "setlinfo");
    }

    private static JsonObject object(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    private static JsonArray array(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && element.isJsonArray() ? element.getAsJsonArray() : null;
    }

    private static String text(JsonObject parent, String key, String defaultValue) {
        JsonElement element = parent.get(key);
        if (element == null || element.isJsonNull()) {
            return defaultValue;
        }
        try {
            return element.getAsString();
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private static BigDecimal decimal(JsonObject parent, String key) {
        String value = text(parent, key, "0");
        if (value == null || value.trim().isEmpty()) {
            return BigDecimal.ZERO.setScale(2);
        }
        try {
            return new BigDecimal(value.trim().replace(",", "")).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            return BigDecimal.ZERO.setScale(2);
        }
    }

    private static int intValue(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        if (element == null || element.isJsonNull()) {
            return 0;
        }
        try {
            return element.getAsInt();
        } catch (Exception e) {
            try {
                return Integer.parseInt(element.getAsString().trim());
            } catch (Exception ignored) {
                return 0;
            }
        }
    }

    private static void copy(JsonObject source, JsonObject target) {
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            target.add(entry.getKey(), entry.getValue());
        }
    }

    private static boolean isResident(String insuType) {
        return insuType != null && insuType.startsWith("39");
    }

    private String messageId() {
        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
        int random = (int) (Math.random() * 10000);
        return mdtrtArea + timestamp + String.format("%04d", random);
    }

    private static String chargeLevel(String category) {
        if ("甲".equals(category)) {
            return "01";
        }
        if ("乙".equals(category)) {
            return "02";
        }
        return "03";
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String trimEnd(String value) {
        String text = value == null ? "" : value.trim();
        while (text.endsWith("/")) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }

    private static final class Pending {
        private final JsonObject input;
        private final Timestamp expireTime;

        private Pending(JsonObject input, Timestamp expireTime) {
            this.input = input;
            this.expireTime = expireTime;
        }
    }
}
