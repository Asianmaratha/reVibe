package com.revibe.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Turns on automatic created_at / updated_at filling. */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
