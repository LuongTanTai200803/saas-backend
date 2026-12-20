package com.saasai.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "prompt_configs")
@Getter
@Setter
public class PromptConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "unique_key")
    private String uniqueKey;

    @Column(name = "assistant_code")
    private String assistantCode;

    @Column(name = "topic_code")
    private String topicCode;

    @Column(name = "group_code")
    private String groupCode;

    @Column(nullable = false)
    private String scope;

    @Column(name = "prompt_text", columnDefinition = "LONGTEXT", nullable = false)
    private String promptText;

    private Integer priority = 100;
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