package com.aes.auth.config;

public class ThreadLocalDatasourceRouterSelectStorage {

    private static final ThreadLocal<String> datasourceName = new ThreadLocal<>();

    public static void setDatasourceNameToSelect(String datasourceNameToSelect) {
        datasourceName.set(datasourceNameToSelect);
    }

    public static String getDatasourceName() {
        return datasourceName.get();
    }

    public static void clear() {
        datasourceName.remove();
    }
}