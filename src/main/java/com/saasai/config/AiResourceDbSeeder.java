package com.saasai.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saasai.entity.Assistant;
import com.saasai.entity.PromptConfig;
import com.saasai.entity.SystemTemplate;
import com.saasai.entity.TemplateRoutingRule;
import com.saasai.feature.ai.TemplateRule;
import com.saasai.repository.AssistantRepository;
import com.saasai.repository.PromptConfigRepository;
import com.saasai.repository.SystemTemplateRepository;
import com.saasai.repository.TemplateRoutingRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
@Profile({ "dev", "prod" })
@RequiredArgsConstructor
public class AiResourceDbSeeder implements CommandLineRunner {

    private final ObjectMapper objectMapper;
    private final AssistantRepository assistantRepository;
    private final PromptConfigRepository promptConfigRepository;
    private final SystemTemplateRepository systemTemplateRepository;
    private final TemplateRoutingRuleRepository routingRuleRepository;

    @Override
    public void run(String... args) throws Exception {
        seedCommonAndAssistantPrompts();
        seedTopicAndGroupPrompts();
        seedRoutingRules();
        seedSystemTemplates();
    }

    private void seedCommonAndAssistantPrompts() throws Exception {
        seedPromptIfMissing(
                "COMMON::",
                null,
                null,
                null,
                "COMMON",
                readResource("classpath:ai-resources/global/Prompt_common.txt"));

        for (String filename : List.of(
                "SYSTEM_INSTRUCTION.txt",
                "PROMPT_SCAN_TEMPLATE.txt",
                "PROMPT_SCAN_TEXT.txt",
                "PROMPT_TEMPLATE_SHORT.txt")) {
            seedPromptIfMissing(
                    "SPECIAL::" + filename,
                    null,
                    null,
                    null,
                    "SPECIAL",
                    readResource("classpath:ai-resources/global/" + filename));
        }

        seedPromptIfMissing(
                "ASSIST::ASSIST_1",
                "ASSIST_1",
                null,
                null,
                "ASSIST",
                readResource("classpath:ai-resources/topics/PROMPT_ASSIST.txt"));

        for (Assistant assistant : assistantRepository.findAll()) {
            if (assistant.getAssistantCode() == null
                    || assistant.getAssistantCode().isBlank()) {
                continue;
            }

            seedPromptIfMissing(
                    "ASSIST::" + assistant.getAssistantCode(),
                    assistant.getAssistantCode(),
                    null,
                    null,
                    "ASSIST",
                    readResource("classpath:ai-resources/topics/PROMPT_ASSIST.txt"));
        }
    }

    private void seedTopicAndGroupPrompts() throws Exception {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

        String[][] topicPromptLocations = {
                { "BAO_CAO", "classpath:ai-resources/topics/BAO_CAO/PROMPT_BAO_CAO.txt" },
                { "CHI_THI", "classpath:ai-resources/topics/CHI_THI/PROMPT_CHI_THI.txt" },
                { "KE_HOACH", "classpath:ai-resources/topics/KE_HOACH/PROMPT_KE_HOACH.txt" },
                { "KET_LUAN", "classpath:ai-resources/topics/KET_LUAN/PROMPT_KET_LUAN.txt" },
                { "NGHI_QUYET", "classpath:ai-resources/topics/NGHI_QUYET/PROMPT_NGHI_QUYET.txt" },
                { "QUY_CHE", "classpath:ai-resources/topics/QUY_CHE/PROMPT_QUY_CHE.txt" },
                { "QUY_DINH", "classpath:ai-resources/topics/QUY_DINH/PROMPT_QUY_DINH.txt" },
                { "QUYET_DINH", "classpath:ai-resources/topics/QUYET_DINH/PROMPT_QUYET_DINH.txt" }
        };

        for (String[] location : topicPromptLocations) {
            seedPromptIfMissing(
                    "TOPIC::" + location[0],
                    null,
                    location[0],
                    null,
                    "TOPIC",
                    readResource(location[1]));
        }

        for (Resource resource : resolver.getResources("classpath*:ai-resources/topics/**/templates/**/PROMPT*.txt")) {
            String topicCode = inferTopicCode(resource);
            String filename = resource.getFilename();

            if (filename != null && "PROMPT.txt".equals(filename)) {
                seedPromptIfMissing(
                        "GROUP::" + topicCode + "::COMMON",
                        null,
                        topicCode,
                        "COMMON",
                        "GROUP",
                        readResource(resource));
                continue;
            }

            if (topicCode != null
                    && filename != null
                    && filename.equals("PROMPT_" + topicCode + ".txt")) {
                seedPromptIfMissing(
                        "TOPIC::" + topicCode,
                        null,
                        topicCode,
                        null,
                        "TOPIC",
                        readResource(resource));
                continue;
            }

            String groupCode = inferGroupCode(resource);
            if (topicCode == null || groupCode == null) {
                continue;
            }

            String uniqueKey = "GROUP::" + topicCode + "::" + groupCode;
            seedPromptIfMissing(
                    uniqueKey,
                    null,
                    topicCode,
                    groupCode,
                    "GROUP",
                    readResource(resource));
        }
    }

    private void seedRoutingRules() throws Exception {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

        for (Resource resource : resolver.getResources("classpath*:ai-resources/topics/**/rules.json")) {
            String topicCode = inferTopicCode(resource);
            if (topicCode == null) {
                continue;
            }

            List<TemplateRule> rules = objectMapper.readValue(
                    resource.getInputStream(),
                    new TypeReference<List<TemplateRule>>() {
                    });

            for (Assistant assistant : assistantRepository.findAll()) {
                if (assistant.getAssistantCode() == null
                        || assistant.getAssistantCode().isBlank()) {
                    continue;
                }

                for (TemplateRule rule : rules) {
                    if (routingRuleRepository
                            .findByAssistantCodeAndTopicCodeAndTemplateCode(
                                    assistant.getAssistantCode(),
                                    topicCode,
                                    rule.templateCode())
                            .isPresent()) {
                        continue;
                    }

                    TemplateRoutingRule dbRule = TemplateRoutingRule.builder()
                            .assistantCode(assistant.getAssistantCode())
                            .topicCode(topicCode)
                            .templateCode(rule.templateCode())
                            .priority(rule.priority())
                            .titleKeywords(objectMapper.writeValueAsString(rule.titleKeywords()))
                            .requiredKeywords(rule.requiredKeywords() == null
                                    ? null
                                    : objectMapper.writeValueAsString(rule.requiredKeywords()))
                            .excludedKeywords(rule.excludedKeywords() == null
                                    ? null
                                    : objectMapper.writeValueAsString(rule.excludedKeywords()))
                            .active(true)
                            .build();

                    routingRuleRepository.save(dbRule);
                }
            }
        }
    }

    private void seedSystemTemplates() throws Exception {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

        for (Resource resource : resolver.getResources("classpath*:ai-resources/topics/**/*.txt")) {
            String filename = resource.getFilename();
            if (filename == null
                    || filename.startsWith("PROMPT_")
                    || filename.startsWith("PROMPT.")
                    || filename.equals("PROMPT.txt")) {
                continue;
            }

            JsonNode root;
            try {
                root = objectMapper.readTree(resource.getInputStream());
            } catch (Exception exception) {
                System.err.println("Skipping invalid template: " + resource.getDescription()
                        + " - " + exception.getMessage());
                continue;
            }
            if (root == null || !root.isObject()) {
                continue;
            }

            String topicCode = inferTopicCode(resource);
            String templateCode = root.path("templateCode").asText("");
            if (topicCode == null || templateCode.isBlank()) {
                templateCode = filename.substring(0, filename.length() - 4);
            }

            String groupCode = inferGroupCode(resource);
            String templateJson = readResource(resource);

            if (systemTemplateRepository
                    .findByTopicCodeAndTemplateCode(topicCode, templateCode)
                    .isPresent()) {
                continue;
            }

            SystemTemplate template = new SystemTemplate();
            template.setTopicCode(topicCode);
            template.setGroupCode(groupCode);
            template.setTemplateCode(templateCode);
            template.setTemplateJson(templateJson);
            template.setActive(true);
            systemTemplateRepository.save(template);
        }
    }

    private void seedPromptIfMissing(
            String uniqueKey,
            String assistantCode,
            String topicCode,
            String groupCode,
            String scope,
            String promptText) {

        if (promptText == null
                || (promptText.isBlank()
                        && !"TOPIC".equals(scope)
                        && !"GROUP".equals(scope))) {
            return;
        }

        if (promptConfigRepository.findByUniqueKey(uniqueKey).isPresent()) {
            return;
        }

        PromptConfig prompt = new PromptConfig();
        prompt.setUniqueKey(uniqueKey);
        prompt.setAssistantCode(assistantCode);
        prompt.setTopicCode(topicCode);
        prompt.setGroupCode(groupCode);
        prompt.setScope(scope);
        prompt.setPromptText(promptText);
        prompt.setPriority(100);
        prompt.setActive(true);
        promptConfigRepository.save(prompt);
    }

    private String readResource(Resource resource) throws Exception {
        return resource.getContentAsString(StandardCharsets.UTF_8).trim();
    }

    private String readResource(String location) throws Exception {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources(location);
        if (resources.length == 0) {
            return "";
        }
        return readResource(resources[0]);
    }

    private String inferTopicCode(Resource resource) throws Exception {
        String path = resource.getURL().getPath().replace("\\", "/");
        int topicsIndex = path.indexOf("/topics/");
        if (topicsIndex < 0) {
            return null;
        }

        String remainder = path.substring(topicsIndex + "/topics/".length());
        int slashIndex = remainder.indexOf('/');
        return slashIndex < 0
                ? remainder.replace(".txt", "").replace(".json", "")
                : remainder.substring(0, slashIndex);
    }

    private String inferGroupCode(Resource resource) throws Exception {
        String path = resource.getURL().getPath().replace("\\", "/");
        int templatesIndex = path.indexOf("/templates/");
        if (templatesIndex < 0) {
            return null;
        }

        String remainder = path.substring(templatesIndex + "/templates/".length());
        int slashIndex = remainder.indexOf('/');
        if (slashIndex < 0) {
            return null;
        }
        return remainder.substring(0, slashIndex);
    }
}
