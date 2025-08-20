package com.aes.auth.config;

import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.dao.annotation.PersistenceExceptionTranslationPostProcessor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.JpaVendorAdapter;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

@Configuration
@RequiredArgsConstructor
public class GeneralConfiguration implements ApplicationContextAware {

    @Value("${app.multitenant.enabled:false}")
    private boolean multiTenantEnabled;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;
    @Value("${spring.datasource.driver-class-name}")
    private String datasourceDriver;
    @Value("${spring.datasource.username}")
    private String datasourceUsername;
    @Value("${spring.datasource.password}")
    private String datasourcePassword;

    @Value("${spring.jpa.database-platform}")
    private String dialect;
    @Value("${spring.jpa.hibernate.naming.physical-strategy}")
    private String namingStrategy;
    @Value("${spring.jpa.show-sql}")
    private String showSql;
    @Value("${spring.jpa.properties.hibernate.jdbc.lob.non_contextual_creation}")
    private String disableNonContextualLobCreation;

    @Value("${db.endpoint.schema.table.sql.path:endpoint_schema_data.sql}")
    private String endpointSchemaTableSqlPath;

    private ApplicationContext applicationContext;
    private DataSource mainDataSource;

    private final Map<Object, Object> dataSourceMap = new LinkedHashMap<>();

    // ---------------- DataSource ----------------
    @Bean
    public DataSource dataSource() {
        mainDataSource = createDataSource(datasourceDriver, datasourceUrl, datasourceUsername, datasourcePassword);
        dataSourceMap.put("main", mainDataSource);

        if (multiTenantEnabled) {
            loadTenantDataSources();
        }

        DatasourceRouter router = new DatasourceRouter();
        router.setDefaultTargetDataSource(mainDataSource);
        router.setTargetDataSources(dataSourceMap);
        return router;
    }

    private boolean isMultiTenantEnabled() {
        try (Connection conn = mainDataSource.getConnection();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT value FROM app_config WHERE key='multiTenantEnabled'")) {

            if (rs.next()) {
                return Boolean.parseBoolean(rs.getString("value"));
            }
        } catch (SQLException e) {
            System.err.println("Error while executing query: " + e.getMessage());
        }
        return multiTenantEnabled;
    }

    private void loadTenantDataSources() {
        try (Connection conn = mainDataSource.getConnection();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT tenantid, dburl, dbuser, dbpassword FROM tenants")) {

            while (rs.next()) {
                String tenantId = rs.getString("tenantid");
                DataSource tenantDS = createDataSource(
                        datasourceDriver,
                        rs.getString("dburl"),
                        rs.getString("dbuser"),
                        rs.getString("dbpassword")
                );

                dataSourceMap.put(tenantId, tenantDS);
                initializeTenantSchema(tenantDS);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to load tenant datasources", e);
        }
    }

    private DataSource createDataSource(String driver, String url, String user, String pass) {
        return DataSourceBuilder.create()
                .driverClassName(driver)
                .url(url)
                .username(user)
                .password(pass)
                .build();
    }

    // ---------------- JPA / EntityManager ----------------
    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory() {
        LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();
        em.setDataSource(dataSource());
        em.setPackagesToScan("com.aes.auth");
        em.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        em.setJpaProperties(jpaProperties());
        return em;
    }

    private Properties jpaProperties() {
        Properties props = new Properties();
        props.setProperty("hibernate.hbm2ddl.auto", "update");
        props.setProperty("hibernate.dialect", dialect);
        props.setProperty("hibernate.physical_naming_strategy", namingStrategy);
        props.setProperty("hibernate.jdbc.lob.non_contextual_creation", disableNonContextualLobCreation);
        return props;
    }

    @Bean
    public PlatformTransactionManager transactionManager(EntityManagerFactory emf) {
        return new JpaTransactionManager(emf);
    }

    @Bean
    public PersistenceExceptionTranslationPostProcessor exceptionTranslation() {
        return new PersistenceExceptionTranslationPostProcessor();
    }

    // ---------------- JdbcTemplate ----------------
    @Bean
    public JdbcTemplate jdbcTemplate() {
        return new JdbcTemplate(dataSource());
    }

    @Bean
    @Scope("prototype")
    public JdbcTemplate getJdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    // ---------------- Schema Initialization ----------------
    private void initializeTenantSchema(DataSource tenantDS) {
        LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();
        em.setDataSource(tenantDS);
        em.setPackagesToScan("com.aes.auth");
        em.setJpaVendorAdapter(new HibernateJpaVendorAdapter());

        Properties props = new Properties();
        props.setProperty("hibernate.hbm2ddl.auto", "update");
        em.setJpaProperties(props);
        em.afterPropertiesSet();
    }

    public void initializeEndpointSchemaTable() {
        try {
            Integer count = jdbcTemplate().queryForObject("SELECT count(*) FROM FDI_EndpointSchema", Integer.class);
            if (count == null || count == 0) {
                try (Connection conn = mainDataSource.getConnection()) {
                    Resource resource = applicationContext.getResource(endpointSchemaTableSqlPath);
                    ScriptUtils.executeSqlScript(conn, resource);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize endpoint schema table", e);
        }
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }
}