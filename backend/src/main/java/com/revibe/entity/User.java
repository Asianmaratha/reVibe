package com.revibe.entity;

import com.revibe.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.USER;

    @Column(length = 20)
    private String phone;

    @Column(length = 100)
    private String city;

    @Column(name = "avatar_url", length = 300)
    private String avatarUrl;

    @Column(nullable = false)
    private boolean enabled = true;

    /** True after the user typed the code that was emailed to them. Login needs both flags. */
    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    /** True after the user typed the code that was sent by SMS to their phone. */
    @Column(name = "phone_verified", nullable = false)
    private boolean phoneVerified = false;
}
