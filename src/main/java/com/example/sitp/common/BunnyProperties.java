package com.example.sitp.common;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.bunny")
public class BunnyProperties {

    private boolean enabled;
    private String streamLibraryId;
    private String streamApiKey;
    private String streamTokenKey;
    private String storageZone;
    private String storageApiKey;
    private String storagePullzoneHost;
    private Duration tokenTtl = Duration.ofHours(1);
}
