package com.clinic.insurance;

import java.io.InputStream;
import java.util.Properties;

/**
 * 医保网关工厂：读取 insurance.properties，创建云医保模拟平台网关。
 */
public final class InsuranceGatewayFactory {

    private static final InsuranceGateway INSTANCE = create();

    private InsuranceGatewayFactory() {
    }

    public static InsuranceGateway get() {
        return INSTANCE;
    }

    private static InsuranceGateway create() {
        Properties properties = new Properties();
        try (InputStream in = InsuranceGatewayFactory.class.getClassLoader()
                .getResourceAsStream("insurance.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new CloudInsuranceGateway(properties);
    }
}
