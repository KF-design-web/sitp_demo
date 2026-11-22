package com.example.sitp.common;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

    private boolean enabled;

    private String endpoint = "http://localhost:9000";
    private String region = "us-east-1";
    private String accessKey;
    private String secretKey;
    private String bucket = "sitp-dev";

    private String publicBaseUrl = "/api/media/pictures";
}
