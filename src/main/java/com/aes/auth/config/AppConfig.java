package com.aes.auth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Getter
@Component
public class AppConfig {

    @Value("${app.multitenant.enabled:true}")
    private boolean multiTenantEnabled;

}