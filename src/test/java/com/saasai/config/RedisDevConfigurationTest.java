package com.saasai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.saasai.feature.ai.TemplateRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RedisDevConfigurationTest {
    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class})
    @Import(RedisConfig.class)
    static class TestApplication {
    }

    @Test
    void devProfileCreatesRedisTemplateWhenEnabled() throws Exception {
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(TestApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.profiles.active=dev", "--app.redis.enabled=true", "--spring.flyway.enabled=false")) {
            assertNotNull(context.getBean(StringRedisTemplate.class));
            TemplateRule rule = context.getBean(ObjectMapper.class).readValue(
                    "{\"templateCode\":\"TEST\",\"priority\":1,\"directory\":\"B\"}",
                    TemplateRule.class);
            assertEquals("TEST", rule.templateCode());
            try (var input = new ClassPathResource("ai-resources/topics/BAO_CAO/rules.json").getInputStream()) {
                List<TemplateRule> rules = context.getBean(ObjectMapper.class).readValue(
                        input, new TypeReference<List<TemplateRule>>() {});
                assertFalse(rules.isEmpty());
            }
        }
    }

    @Test
    @EnabledIfSystemProperty(named = "redis.integration", matches = "true")
    void devProfileConnectsToLocalRedis() {
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(TestApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.profiles.active=dev", "--app.redis.enabled=true", "--spring.flyway.enabled=false");
             var connection = context.getBean(StringRedisTemplate.class).getConnectionFactory().getConnection()) {
            assertEquals("PONG", connection.ping());
        }
    }

}
