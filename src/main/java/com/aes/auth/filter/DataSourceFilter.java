package com.aes.auth.filter;


import com.aes.auth.config.AppConfig;
import com.aes.auth.config.ThreadLocalDatasourceRouterSelectStorage;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.io.IOException;

@Component
@RequiredArgsConstructor
public class DataSourceFilter implements Filter {

    private final AppConfig appConfig;

    private static final String DEFAULT_TENANT = "main";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String headerTenant = httpRequest.getHeader("X-Tenant-ID");

        try {
            if (!appConfig.isMultiTenantEnabled()) {
                ThreadLocalDatasourceRouterSelectStorage.setDatasourceNameToSelect(DEFAULT_TENANT);
            } else {
                ThreadLocalDatasourceRouterSelectStorage.setDatasourceNameToSelect(
                        headerTenant != null && !headerTenant.isBlank()
                                ? headerTenant
                                : DEFAULT_TENANT
                );
            }

            chain.doFilter(request, response);
        } finally {
            ThreadLocalDatasourceRouterSelectStorage.clear();
        }
    }
}