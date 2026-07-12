package com.copyright.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Data
@Configuration
@ConfigurationProperties(prefix = "fisco")
public class FiscoConfig {

    private int groupId = 1;
    private String webaseFrontUrl;
    private String userAddress;
    private Contracts contracts = new Contracts();

    /** sdk / webase，默认 webase */
    private String mode = "webase";

    /** SDK直连配置 */
    private Sdk sdk = new Sdk();

    @Data
    public static class Contracts {
        private String copyrightRegistry;
        private String licenseManager;
        private String transferManager;
        private String versionRecord;
    }

    @Data
    public static class Sdk {
        /** 证书目录 */
        private String certPath = "./conf";
        /** 节点连接地址列表，格式 ip:channelPort */
        private String[] peers = {"127.0.0.1:20200"};
    }

    public boolean isSdkMode() {
        return "sdk".equalsIgnoreCase(mode);
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
