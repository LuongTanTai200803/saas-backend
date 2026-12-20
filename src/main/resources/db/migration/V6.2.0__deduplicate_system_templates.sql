DELETE duplicate
FROM system_templates AS duplicate
INNER JOIN system_templates AS keep_row
    ON keep_row.topic_code = duplicate.topic_code
   AND keep_row.template_code = duplicate.template_code
   AND keep_row.id < duplicate.id;

ALTER TABLE system_templates
    DROP INDEX uk_system_template;

ALTER TABLE system_templates
    DROP COLUMN assistant_code;

ALTER TABLE system_templates
    ADD UNIQUE INDEX uk_system_template_topic_code_template_code
        (topic_code, template_code);
