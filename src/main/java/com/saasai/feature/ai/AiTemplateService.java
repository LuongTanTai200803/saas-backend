package com.saasai.feature.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.saasai.repository.ChatSessionRepository;
import com.saasai.repository.PromptConfigRepository;
import com.saasai.repository.SystemTemplateRepository;

import java.util.Map;

import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.saasai.entity.ChatSession;
import com.saasai.entity.PromptConfig;
import com.saasai.entity.SystemTemplate;

@Service
@RequiredArgsConstructor
public class AiTemplateService {

        private final TemplateRoutingService templateRoutingService;
        private final AiResourceService aiResourceService;
        private final ChatSessionRepository chatSessionRepository;
        private final ObjectMapper objectMapper;
        private final SystemTemplateRepository systemTemplateRepository;
        private final PromptConfigRepository promptConfigRepository;

        public AiTemplateContent resolve(
                        ChatSession session,
                        String topicCode,
                        String documentTitle) {

                if (session == null) {
                        throw new IllegalArgumentException("Chat session must not be null");
                }

                String templateDefinition = session.getTemplateDefinitionJson();

                if (templateDefinition == null || templateDefinition.isBlank()) {
                        String assistantCode = session.getAssistant().getAssistantCode();

                        TemplateRouteResult route = templateRoutingService.resolve(
                                        assistantCode,
                                        topicCode,
                                        documentTitle);
                        ResolvedTemplate resolved = resolveTemplateDbFirst(
                                        assistantCode,
                                        route.topicCode(),
                                        route.templateCode());

                        String resolvedTemplateCode = resolveTemplateCode(
                                        route.templateCode(),
                                        resolved.templateContent());

                        templateDefinition = markAsSystemTemplate(
                                        resolved.templateContent(),
                                        route.topicCode(),
                                        resolvedTemplateCode);

                        session.setTemplateDefinitionJson(templateDefinition);
                        chatSessionRepository.save(session);

                        return new AiTemplateContent(
                                        route.topicCode(),
                                        resolvedTemplateCode,
                                        resolved.templateFileName(),
                                        loadPromptDbFirst(assistantCode, route.topicCode(), null, "COMMON"),
                                        loadPromptDbFirst(assistantCode, route.topicCode(), null, "ASSIST"),
                                        loadPromptDbFirst(assistantCode, route.topicCode(), null, "TOPIC"),
                                        templateDefinition,
                                        resolved.groupPrompt());
                }

                // check template origin
                JsonNode definition = readTemplateDefinition(templateDefinition);

                String templateOrigin = definition.path("templateOrigin").asText();
                if (templateOrigin.isBlank()) {
                        templateOrigin = definition.path("source").asText();
                }

                if ("SYSTEM".equalsIgnoreCase(templateOrigin)) {
                        String savedTopicCode = definition.path("topicCode").asText();
                        String savedTemplateCode = definition.path("templateCode").asText();

                        String assistantCode = session.getAssistant().getAssistantCode();

                        ResolvedTemplate resolved = resolveTemplateDbFirst(
                                        assistantCode,
                                        savedTopicCode,
                                        savedTemplateCode);
                        String resolvedTemplateCode = resolveTemplateCode(
                                        savedTemplateCode,
                                        resolved.templateContent());
                        if (!resolved.templateFileName().equals(resolvedTemplateCode + ".txt")) {
                                throw new IllegalStateException(
                                                "Không tìm thấy system template đã lưu: " + savedTemplateCode);
                        }

                        if (!resolvedTemplateCode.equals(savedTemplateCode)) {
                                templateDefinition = markAsSystemTemplate(
                                                resolved.templateContent(),
                                                savedTopicCode,
                                                resolvedTemplateCode);
                                session.setTemplateDefinitionJson(templateDefinition);
                                chatSessionRepository.save(session);
                        }

                        return new AiTemplateContent(
                                        savedTopicCode,
                                        resolvedTemplateCode,
                                        resolved.templateFileName(),
                                        loadPromptDbFirst(assistantCode, savedTopicCode, null, "COMMON"),
                                        loadPromptDbFirst(assistantCode, savedTopicCode, null, "ASSIST"),
                                        loadPromptDbFirst(assistantCode, savedTopicCode, null, "TOPIC"),
                                        templateDefinition,
                                        resolved.groupPrompt());
                }

                String assistantCode = session.getAssistant().getAssistantCode();

                return new AiTemplateContent(
                                topicCode,
                                "USER_UPLOAD",
                                "USER_UPLOAD",
                                loadPromptDbFirst(assistantCode, topicCode, null, "COMMON"),
                                loadPromptDbFirst(assistantCode, topicCode, null, "ASSIST"),
                                loadPromptDbFirst(assistantCode, topicCode, null, "TOPIC"),
                                templateDefinition,
                                "");
        }

        public AiTemplateContent resolve(
                        String topicCode,
                        String documentTitle) {
                throw new IllegalStateException(
                                "Render flow phải cung cấp ChatSession "
                                                + "để resolve template");
        }

        // Chọn template hệ thống cho session
        @Transactional
        public Map<String, String> selectSystemTemplate(
                        String userId,
                        String sessionUuid,
                        String topicCode,
                        String templateCode) {

                ChatSession session = chatSessionRepository
                                .findBySessionUuidAndUser_UserId(sessionUuid, userId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Session không tồn tại hoặc không thuộc user"));

                if (session.getStatus() == ChatSession.SessionStatus.CLOSED) {
                        throw new IllegalArgumentException("Session đã đóng");
                }

                String assistantCode = session.getAssistant().getAssistantCode();

                ResolvedTemplate resolved = resolveTemplateDbFirst(
                                assistantCode,
                                topicCode,
                                templateCode);
                if (!templateCode.concat(".txt").equals(resolved.templateFileName())) {
                        throw new IllegalArgumentException("Không tìm thấy mẫu template đã chọn");
                }

                try {
                        JsonNode node = objectMapper.readTree(resolved.templateContent());

                        if (!node.isObject()) {
                                throw new IllegalArgumentException("Nội dung template không phải JSON object");
                        }

                        ObjectNode definition = ((ObjectNode) node).deepCopy();
                        definition.put("source", "SYSTEM");
                        definition.put("topicCode", topicCode);
                        definition.put("templateCode", templateCode);

                        session.setTemplateDefinitionJson(
                                        objectMapper.writeValueAsString(definition));
                        chatSessionRepository.save(session);

                        return Map.of(
                                        "sessionUuid", sessionUuid,
                                        "source", "SYSTEM",
                                        "topicCode", topicCode,
                                        "templateCode", templateCode);
                } catch (JsonProcessingException exception) {
                        throw new IllegalStateException(
                                        "Không thể đọc JSON của template " + templateCode,
                                        exception);
                }
        }

        // Load template content from DB first, if not found then load from resource
        private ResolvedTemplate resolveTemplateDbFirst(
                        String assistantCode,
                        String topicCode,
                        String templateCode) {

                var dbTemplate = "COMMON".equalsIgnoreCase(templateCode)
                                ? systemTemplateRepository
                                                .findFirstByTopicCodeAndTemplateCodeContainingAndActiveTrueOrderByIdAsc(
                                                                topicCode,
                                                                "MAU_CHUNG")
                                : systemTemplateRepository
                                                .findByTopicCodeAndTemplateCodeAndActiveTrue(
                                                                topicCode,
                                                                templateCode);

                if (dbTemplate.isPresent()) {
                        SystemTemplate template = dbTemplate.get();

                        String groupPrompt = loadPromptDbFirst(
                                        assistantCode,
                                        topicCode,
                                        template.getGroupCode(),
                                        "GROUP");

                        if (groupPrompt == null || groupPrompt.isBlank()) {
                                groupPrompt = aiResourceService.resolveTemplate(
                                                topicCode,
                                                templateCode).groupPrompt();
                        }

                        return new ResolvedTemplate(
                                        template.getTemplateCode() + ".txt",
                                        template.getTemplateJson(),
                                        groupPrompt);
                }

                return aiResourceService.resolveTemplate(
                                topicCode,
                                templateCode);
        }

        // Mark template as system template
        private String markAsSystemTemplate(
                        String templateJson,
                        String topicCode,
                        String templateCode) {

                JsonNode node = readTemplateDefinition(templateJson);

                if (!node.isObject()) {
                        throw new IllegalStateException("Template phải là JSON object");
                }

                ObjectNode definition = ((ObjectNode) node).deepCopy();

                String source = definition.path("source").asText();

                if (!"SYSTEM".equalsIgnoreCase(source)
                                && !"USER_UPLOAD".equalsIgnoreCase(source)) {
                        definition.put("source", "SYSTEM");
                }

                definition.put("templateOrigin", "SYSTEM");
                definition.put("topicCode", topicCode);
                definition.put("templateCode", templateCode);

                try {
                        return objectMapper.writeValueAsString(definition);
                } catch (JsonProcessingException exception) {
                        throw new IllegalStateException("Không thể lưu JSON template", exception);
                }
        }

        private String resolveTemplateCode(
                        String requestedTemplateCode,
                        String templateJson) {
                if (!"COMMON".equalsIgnoreCase(requestedTemplateCode)) {
                        return requestedTemplateCode;
                }

                String actualTemplateCode = readTemplateDefinition(templateJson)
                                .path("templateCode")
                                .asText();
                if (actualTemplateCode.isBlank()) {
                        throw new IllegalStateException(
                                        "Template dự phòng không có templateCode hợp lệ");
                }
                return actualTemplateCode;
        }

        private String loadPromptDbFirst(
                        String assistantCode,
                        String topicCode,
                        String groupCode,
                        String scope) {

                String dbPrompt = promptConfigRepository
                                .findByActiveTrueOrderByPriorityAsc()
                                .stream()
                                .filter(prompt -> scope.equals(prompt.getScope()))
                                .filter(prompt -> matchesPromptScope(
                                                prompt,
                                                assistantCode,
                                                topicCode,
                                                groupCode,
                                                scope))
                                .sorted((left, right) -> {
                                        boolean leftExact = left.getAssistantCode() != null
                                                        && left.getAssistantCode().equals(assistantCode);
                                        boolean rightExact = right.getAssistantCode() != null
                                                        && right.getAssistantCode().equals(assistantCode);
                                        if (leftExact != rightExact) {
                                                return leftExact ? -1 : 1;
                                        }
                                        return Integer.compare(
                                                        right.getPriority() == null ? 0 : right.getPriority(),
                                                        left.getPriority() == null ? 0 : left.getPriority());
                                })
                                .map(PromptConfig::getPromptText)
                                .filter(promptText -> promptText != null && !promptText.isBlank())
                                .findFirst()
                                .orElse("");

                if (!dbPrompt.isBlank()) {
                        return dbPrompt;
                }

                return switch (scope) {
                        case "COMMON" -> aiResourceService.loadCommonPrompt();
                        case "ASSIST" -> aiResourceService.loadAssistPrompt();
                        case "TOPIC" -> aiResourceService.loadTopicPrompt(topicCode);
                        case "GROUP" -> "";
                        default -> "";
                };
        }

        private JsonNode readTemplateDefinition(String templateJson) {
                try {
                        return objectMapper.readTree(templateJson);
                } catch (JsonProcessingException exception) {
                        throw new IllegalStateException("Template JSON không hợp lệ", exception);
                }
        }

        private boolean matchesPromptScope(
                        PromptConfig prompt,
                        String assistantCode,
                        String topicCode,
                        String groupCode,
                        String scope) {

                return switch (scope) {
                        case "COMMON" -> prompt.getAssistantCode() == null
                                        && prompt.getTopicCode() == null
                                        && prompt.getGroupCode() == null;
                        case "ASSIST" -> prompt.getTopicCode() == null
                                        && prompt.getGroupCode() == null
                                        && (prompt.getAssistantCode() == null
                                                        || prompt.getAssistantCode().equals(assistantCode));
                        case "TOPIC" -> prompt.getTopicCode() != null
                                        && prompt.getTopicCode().equals(topicCode)
                                        && prompt.getGroupCode() == null
                                        && (prompt.getAssistantCode() == null
                                                        || prompt.getAssistantCode().equals(assistantCode));
                        case "GROUP" -> prompt.getTopicCode() != null
                                        && prompt.getTopicCode().equals(topicCode)
                                        && groupCode != null
                                        && groupCode.equals(prompt.getGroupCode())
                                        && (prompt.getAssistantCode() == null
                                                        || prompt.getAssistantCode().equals(assistantCode));
                        default -> false;
                };
        }
}