package com.example.adplatform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "platform_roles")
public class PlatformRole {

    @Id
    @Column(length = 24)
    private String code;

    @Column(nullable = false, length = 40)
    private String name;

    protected PlatformRole() {
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }
}
