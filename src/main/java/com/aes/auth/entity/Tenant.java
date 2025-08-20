package com.aes.auth.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "tenants")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tenant {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "tenantid", unique = true, nullable = false)
    private String tenantId;

    @Column(name = "dburl", nullable = false)
    private String dbUrl;

    @Column(name = "dbuser", nullable = false)
    private String dbUser;

    @Column(name = "dbpassword", nullable = false)
    private String dbPassword;
}