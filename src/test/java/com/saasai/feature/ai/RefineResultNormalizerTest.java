package com.saasai.feature.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class RefineResultNormalizerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void clearsParentDetailsWhenSubsectionsExistAndPreservesTheirContent() throws Exception {
        String input = """
                {
                  "cacMuc": [
                    {
                      "tieuMuc": [{"noiDungChiTiet": "Nội dung tiểu mục"}],
                      "noiDungChiTiet": "Nội dung bị ghi nhầm vào mục cha"
                    },
                    {
                      "tieuMuc": [],
                      "noiDungChiTiet": "Nội dung không có tiểu mục"
                    }
                  ]
                }
                """;

        JsonNode result = objectMapper.readTree(
                RefineResultNormalizer.clearParentContentWithSubsections(input, objectMapper));

        assertEquals("", result.at("/cacMuc/0/noiDungChiTiet").asText());
        assertEquals("Nội dung tiểu mục", result.at("/cacMuc/0/tieuMuc/0/noiDungChiTiet").asText());
        assertEquals("Nội dung không có tiểu mục", result.at("/cacMuc/1/noiDungChiTiet").asText());
    }

    @Test
    void leavesContentUnchangedWhenNoSubsectionsExist() {
        String input = """
                {"cacMuc":[{"tieuMuc":[],"noiDungChiTiet":"Giữ nguyên"}]}
                """;

        assertEquals(input, RefineResultNormalizer.clearParentContentWithSubsections(input, objectMapper));
    }
}
