package com.novadesk.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "sys_user")
public class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String account;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(length = 64)
    private String role;

    @Column(length = 255)
    private String avatar;

    @Column(length = 128)
    private String team;

    @Column(length = 1000)
    private String bio;

    @Column(name = "default_model", length = 128)
    private String defaultModel;

    @Column(length = 32)
    private String theme;
}
