package com.example.sitp.common;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.bunny.enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryVideoStorageService implements VideoStorageService {

    @Override
    public String resolvePlayableUrl(String reference) {

        return reference;
    }
}
