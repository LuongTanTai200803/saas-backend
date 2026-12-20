UPDATE assistants
SET assistant_code = CASE assistant_id
    WHEN 1 THEN 'ASSIST_1'
    WHEN 2 THEN 'ASSIST_2'
    WHEN 3 THEN 'ASSIST_3'
    WHEN 4 THEN 'ASSIST_4'
    WHEN 5 THEN 'ASSIST_5'
    WHEN 6 THEN 'ASSIST_6'
    WHEN 7 THEN 'ASSIST_7'
    WHEN 8 THEN 'ASSIST_8'
    WHEN 9 THEN 'ASSIST_9'
    ELSE CONCAT('ASSIST_', assistant_id)
END
WHERE assistant_code IS NULL;

CREATE TABLE IF NOT EXISTS prompt_configs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    unique_key VARCHAR(255) NULL,
    assistant_code VARCHAR(50) NULL,
    topic_code VARCHAR(100) NULL,
    group_code VARCHAR(100) NULL,
    scope VARCHAR(20) NOT NULL,
    prompt_text LONGTEXT NOT NULL,
    priority INT NOT NULL DEFAULT 100,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME,
    UNIQUE INDEX uk_prompt_configs_unique_key (unique_key)
);

CREATE TABLE IF NOT EXISTS system_templates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assistant_code VARCHAR(50) NOT NULL,
    topic_code VARCHAR(100) NOT NULL,
    group_code VARCHAR(100) NULL,
    template_code VARCHAR(200) NOT NULL,
    template_json JSON NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME,
    UNIQUE INDEX uk_system_template
        (assistant_code, topic_code, template_code)
);

CREATE TABLE IF NOT EXISTS template_routing_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assistant_code VARCHAR(50) NOT NULL,
    topic_code VARCHAR(100) NOT NULL,
    template_code VARCHAR(200) NOT NULL,
    priority INT NOT NULL,
    title_keywords JSON NOT NULL,
    required_keywords JSON NULL,
    excluded_keywords JSON NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME,
    UNIQUE INDEX uk_routing_rule
        (assistant_code, topic_code, template_code)
);