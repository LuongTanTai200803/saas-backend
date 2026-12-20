package com.saasai.admin;

import com.saasai.entity.PromptConfig;
import com.saasai.entity.SystemTemplate;
import com.saasai.entity.TemplateRoutingRule;
import com.saasai.feature.ai.ApiResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/ai-config")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AiConfigAdminController {

    private final AiConfigAdminService service;

    @GetMapping("/prompts")
    public ResponseEntity<ApiResponseDTO<List<PromptConfig>>> listPrompts() {
        return ResponseEntity.ok(ApiResponseDTO.success("OK", service.listPrompts()));
    }

    @GetMapping("/prompts/{id}")
    public ResponseEntity<ApiResponseDTO<PromptConfig>> getPrompt(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponseDTO.success("OK", service.getPrompt(id)));
    }

    @PostMapping("/prompts")
    public ResponseEntity<ApiResponseDTO<PromptConfig>> createPrompt(
            @Valid @RequestBody AiConfigAdminDTO.PromptRequest request) {
        return ResponseEntity.ok(ApiResponseDTO.success("Created", service.createOrUpdatePrompt(null, request)));
    }

    @PutMapping("/prompts/{id}")
    public ResponseEntity<ApiResponseDTO<PromptConfig>> updatePrompt(
            @PathVariable Long id,
            @Valid @RequestBody AiConfigAdminDTO.PromptRequest request) {
        return ResponseEntity.ok(ApiResponseDTO.success("Updated", service.createOrUpdatePrompt(id, request)));
    }

    @DeleteMapping("/prompts/{id}")
    public ResponseEntity<ApiResponseDTO<Void>> deletePrompt(@PathVariable Long id) {
        service.deletePrompt(id);
        return ResponseEntity.ok(ApiResponseDTO.success("Deleted", null));
    }

    @GetMapping("/templates")
    public ResponseEntity<ApiResponseDTO<List<SystemTemplate>>> listTemplates() {
        return ResponseEntity.ok(ApiResponseDTO.success("OK", service.listTemplates()));
    }

    @GetMapping("/templates/{id}")
    public ResponseEntity<ApiResponseDTO<SystemTemplate>> getTemplate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponseDTO.success("OK", service.getTemplate(id)));
    }

    @PostMapping("/templates")
    public ResponseEntity<ApiResponseDTO<SystemTemplate>> createTemplate(
            @Valid @RequestBody AiConfigAdminDTO.TemplateRequest request) {
        return ResponseEntity.ok(ApiResponseDTO.success("Created", service.createOrUpdateTemplate(null, request)));
    }

    @PutMapping("/templates/{id}")
    public ResponseEntity<ApiResponseDTO<SystemTemplate>> updateTemplate(
            @PathVariable Long id,
            @Valid @RequestBody AiConfigAdminDTO.TemplateRequest request) {
        return ResponseEntity.ok(ApiResponseDTO.success("Updated", service.createOrUpdateTemplate(id, request)));
    }

    @DeleteMapping("/templates/{id}")
    public ResponseEntity<ApiResponseDTO<Void>> deleteTemplate(@PathVariable Long id) {
        service.deleteTemplate(id);
        return ResponseEntity.ok(ApiResponseDTO.success("Deleted", null));
    }

    @GetMapping("/routing-rules")
    public ResponseEntity<ApiResponseDTO<List<TemplateRoutingRule>>> listRoutingRules() {
        return ResponseEntity.ok(ApiResponseDTO.success("OK", service.listRoutingRules()));
    }

    @GetMapping("/routing-rules/{id}")
    public ResponseEntity<ApiResponseDTO<TemplateRoutingRule>> getRoutingRule(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponseDTO.success("OK", service.getRoutingRule(id)));
    }

    @PostMapping("/routing-rules")
    public ResponseEntity<ApiResponseDTO<TemplateRoutingRule>> createRoutingRule(
            @Valid @RequestBody AiConfigAdminDTO.RoutingRuleRequest request) {
        return ResponseEntity.ok(ApiResponseDTO.success("Created", service.createOrUpdateRoutingRule(null, request)));
    }

    @PutMapping("/routing-rules/{id}")
    public ResponseEntity<ApiResponseDTO<TemplateRoutingRule>> updateRoutingRule(
            @PathVariable Long id,
            @Valid @RequestBody AiConfigAdminDTO.RoutingRuleRequest request) {
        return ResponseEntity.ok(ApiResponseDTO.success("Updated", service.createOrUpdateRoutingRule(id, request)));
    }

    @DeleteMapping("/routing-rules/{id}")
    public ResponseEntity<ApiResponseDTO<Void>> deleteRoutingRule(@PathVariable Long id) {
        service.deleteRoutingRule(id);
        return ResponseEntity.ok(ApiResponseDTO.success("Deleted", null));
    }
}
