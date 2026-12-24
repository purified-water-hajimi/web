package com.example.adplatform.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "slots")
public class Slot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "member_id")
    private long memberId;
    private String code;
    private String name;
    private boolean enabled = true;

    protected Slot() {}

    public Slot(long owner, String code, String name) {
        memberId = owner;
        this.code = code;
        this.name = name;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }
}
