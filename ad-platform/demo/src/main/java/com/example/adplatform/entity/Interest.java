package com.example.adplatform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "interests")
public class Interest {

    @Id
    @Column(length = 64)
    private String visitor;

    @Column(nullable = false, length = 40)
    private String category;

    protected Interest() {}

    public String getCategory() {
        return category;
    }
}
