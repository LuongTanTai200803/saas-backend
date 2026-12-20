package com.saasai.feature.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class RefineResultNormalizer {

    private static final Logger log = LoggerFactory.getLogger(RefineResultNormalizer.class);

    private RefineResultNormalizer() {
    }

    static String clearParentContentWithSubsections(
            String content,
            ObjectMapper objectMapper) {
        try {
            JsonNode root = objectMapper.readTree(content);
            JsonNode sections = root == null ? null : root.get("cacMuc");
            if (sections == null || !sections.isArray()) {
                return content;
            }

            boolean changed = false;
            for (JsonNode section : sections) {
                if (!(section instanceof ObjectNode sectionObject)) {
                    continue;
                }

                JsonNode subsections = sectionObject.get("tieuMuc");
                if (subsections == null || !subsections.isArray() || subsections.isEmpty()) {
                    continue;
                }

                JsonNode detail = sectionObject.get("noiDungChiTiet");
                if (detail == null || !detail.isTextual() || !detail.textValue().isEmpty()) {
                    sectionObject.put("noiDungChiTiet", "");
                    changed = true;
                }
            }

            return changed ? objectMapper.writeValueAsString(root) : content;
        } catch (JsonProcessingException exception) {
            log.warn("Could not normalize refine JSON; returning the original AI response", exception);
            return content;
        }
    }
}
