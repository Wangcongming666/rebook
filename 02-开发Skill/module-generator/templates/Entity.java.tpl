package com.rednote.domain.${module};

import java.time.LocalDateTime;

/**
 * 纯领域实体（严禁引入 Spring / MyBatis / Servlet 框架注解）
 */
public class ${Entity} {
    private Long id;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
