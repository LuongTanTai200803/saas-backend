package com.saasai.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "system_templates")
@Getter
@Setter
public class SystemTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "topic_code", nullable = false)
    private String topicCode;

    @Column(name = "group_code")
    private String groupCode;

    @Column(name = "template_code", nullable = false)
    private String templateCode;

    @Column(columnDefinition = "JSON", nullable = false)
    private String templateJson;

    private Boolean active = true;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
