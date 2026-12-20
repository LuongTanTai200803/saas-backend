package com.saasai.entity;

import jakarta.persistence.Entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "template_routing_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TemplateRoutingRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "assistant_code", nullable = false)
    private String assistantCode;

    @Column(name = "topic_code", nullable = false)
    private String topicCode;

    @Column(name = "template_code", nullable = false)
    private String templateCode;

    @Column(nullable = false)
    private Integer priority;

    @Column(name = "title_keywords", columnDefinition = "JSON", nullable = false)
    private String titleKeywords;

    @Column(name = "required_keywords", columnDefinition = "JSON")
    private String requiredKeywords;

    @Column(name = "excluded_keywords", columnDefinition = "JSON")
    private String excludedKeywords;

    @Column(nullable = false)
    private Boolean active = true;
}