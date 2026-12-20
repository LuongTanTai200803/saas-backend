package com.saasai.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class AiConfigAdminDTO {

    public record PromptRequest(
            String uniqueKey,
            String assistantCode,
            String topicCode,
            String groupCode,
            @NotBlank String scope,
            @NotBlank String promptText,
            @NotNull Integer priority,
            Boolean active) {
    }

    public record TemplateRequest(
            @NotBlank String topicCode,
            String groupCode,
            @NotBlank String templateCode,
            @NotBlank String templateJson,
            Boolean active) {
    }

    public record RoutingRuleRequest(
            @NotBlank String assistantCode,
            @NotBlank String topicCode,
            @NotBlank String templateCode,
            @NotNull Integer priority,
            @NotNull List<String> titleKeywords,
            List<String> requiredKeywords,
            List<String> excludedKeywords,
            Boolean active) {
    }
}
