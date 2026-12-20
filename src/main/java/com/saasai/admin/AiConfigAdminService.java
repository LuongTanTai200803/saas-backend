package com.saasai.admin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saasai.entity.PromptConfig;
import com.saasai.entity.SystemTemplate;
import com.saasai.entity.TemplateRoutingRule;
import com.saasai.repository.PromptConfigRepository;
import com.saasai.repository.SystemTemplateRepository;
import com.saasai.repository.TemplateRoutingRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiConfigAdminService {

    private final PromptConfigRepository promptRepository;
    private final SystemTemplateRepository templateRepository;
    private final TemplateRoutingRuleRepository routingRepository;
    private final ObjectMapper objectMapper;

    public List<PromptConfig> listPrompts() {
        return promptRepository.findAll();
    }

    public PromptConfig getPrompt(Long id) {
        return promptRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Prompt không tồn tại: " + id));
    }

    @Transactional
    public PromptConfig createOrUpdatePrompt(Long id, AiConfigAdminDTO.PromptRequest request) {
        PromptConfig prompt = id == null
                ? new PromptConfig()
                : promptRepository.findById(id)
                        .orElseThrow(() -> new IllegalArgumentException("Prompt không tồn tại: " + id));

        prompt.setUniqueKey(request.uniqueKey());
        prompt.setAssistantCode(request.assistantCode());
        prompt.setTopicCode(request.topicCode());
        prompt.setGroupCode(request.groupCode());
        prompt.setScope(request.scope().toUpperCase());
        prompt.setPromptText(request.promptText());
        prompt.setPriority(request.priority());
        prompt.setActive(request.active() == null ? true : request.active());
        return promptRepository.save(prompt);
    }

    public void deletePrompt(Long id) {
        promptRepository.deleteById(id);
    }

    public List<SystemTemplate> listTemplates() {
        return templateRepository.findAll();
    }

    public SystemTemplate getTemplate(Long id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Template không tồn tại: " + id));
    }

    @Transactional
    public SystemTemplate createOrUpdateTemplate(Long id, AiConfigAdminDTO.TemplateRequest request) {
        validateTemplateJson(request.templateJson());

        SystemTemplate template = id == null
                ? new SystemTemplate()
                : templateRepository.findById(id)
                        .orElseThrow(() -> new IllegalArgumentException("Template không tồn tại: " + id));

        template.setTopicCode(request.topicCode());
        template.setGroupCode(request.groupCode());
        template.setTemplateCode(request.templateCode());
        template.setTemplateJson(request.templateJson());
        template.setActive(request.active() == null ? true : request.active());
        return templateRepository.save(template);
    }

    public void deleteTemplate(Long id) {
        templateRepository.deleteById(id);
    }

    public List<TemplateRoutingRule> listRoutingRules() {
        return routingRepository.findAll();
    }

    public TemplateRoutingRule getRoutingRule(Long id) {
        return routingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Routing rule không tồn tại: " + id));
    }

    @Transactional
    public TemplateRoutingRule createOrUpdateRoutingRule(
            Long id,
            AiConfigAdminDTO.RoutingRuleRequest request) {

        TemplateRoutingRule rule = id == null
                ? new TemplateRoutingRule()
                : routingRepository.findById(id)
                        .orElseThrow(() -> new IllegalArgumentException("Routing rule không tồn tại: " + id));

        rule.setAssistantCode(request.assistantCode());
        rule.setTopicCode(request.topicCode());
        rule.setTemplateCode(request.templateCode());
        rule.setPriority(request.priority());

        try {
            rule.setTitleKeywords(objectMapper.writeValueAsString(request.titleKeywords()));
            rule.setRequiredKeywords(request.requiredKeywords() == null
                    ? null
                    : objectMapper.writeValueAsString(request.requiredKeywords()));
            rule.setExcludedKeywords(request.excludedKeywords() == null
                    ? null
                    : objectMapper.writeValueAsString(request.excludedKeywords()));
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Danh sách keyword không hợp lệ", exception);
        }

        rule.setActive(request.active() == null ? true : request.active());
        return routingRepository.save(rule);
    }

    public void deleteRoutingRule(Long id) {
        routingRepository.deleteById(id);
    }

    private void validateTemplateJson(String templateJson) {
        try {
            var root = objectMapper.readTree(templateJson);
            if (root == null || !root.isObject()) {
                throw new IllegalArgumentException("templateJson phải là JSON object");
            }
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("templateJson không hợp lệ", exception);
        }
    }
}
