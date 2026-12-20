package com.saasai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saasai.config.DocumentRules;
import com.saasai.dto.ExportResult;
import com.saasai.dto.DocumentFormDTO;
import com.saasai.entity.ChatSession;
import com.saasai.feature.ai.AiTemplateContent;
import com.saasai.feature.ai.AiTemplateService;
import com.saasai.feature.ai.NghiQuyetExportService;
import com.saasai.feature.ai.TemplateDocument;
import com.saasai.feature.ai.TemplateSpecParser;
import com.saasai.repository.ChatSessionRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ExportServiceTest {
    private ExportResult export(String format, String topic) throws Exception {
        return export(format, topic, false);
    }

    private ExportResult export(String format, String topic, boolean invalidDocx) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ChatSessionRepository sessions = mock(ChatSessionRepository.class);
        DraftFileService drafts = mock(DraftFileService.class);
        AiTemplateService templates = mock(AiTemplateService.class);
        ChatSession session = ChatSession.builder()
                .sessionUuid("session-a")
                .status(ChatSession.SessionStatus.DRAFT)
                .build();
        when(sessions.findBySessionUuidAndUser_UserId("session-a", "user-a")).thenReturn(Optional.of(session));
        when(drafts.getFormDataBySession("session-a", "user-a"))
                .thenReturn("{\"tenVanBan\":\"Test document\",\"mauVanBan\":\"fixture\"}");
        String definition = "{\"cacMuc\":[{\"code\":\"1\",\"tieuDeMuc\":\"Test section\","
                + "\"noiDungChiTiet\":\"Độc lập - Tự do - Hạnh phúc\"}]}";
        when(templates.resolve(eq(session), any(), any()))
                .thenReturn(new AiTemplateContent(topic, "TEST", null, null, null, null, definition, null));
        NghiQuyetExportService renderer = new NghiQuyetExportService(mapper, new TemplateSpecParser(mapper));
        if (invalidDocx) {
            renderer = spy(renderer);
            doReturn("invalid docx".getBytes(java.nio.charset.StandardCharsets.UTF_8))
                    .when(renderer).renderNghiQuyetDocx(any(), any(), any(), any(), any());
        }
        ExportService service = new ExportService(sessions, drafts, mapper, mock(DocumentRenderService.class),
                mock(DocumentRules.class), renderer, templates);
        return service.export("session-a", format, "user-a");
    }

    @ParameterizedTest
    @ValueSource(strings = { "NGHI_QUYET", "BAO_CAO" })
    void pdfUsesRenderedDocxTemplateAndPreservesVietnameseText(String topic) throws Exception {
        ExportResult result = export("PDF", topic);

        assertEquals("application/pdf", result.mediaType().toString());
        assertTrue(result.fileName().endsWith(".pdf"));
        assertEquals("%PDF", new String(result.bytes(), 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
        try (PDDocument pdf = PDDocument.load(result.bytes())) {
            assertEquals(1, pdf.getNumberOfPages());
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("ĐẢNG CỘNG SẢN VIỆT NAM"), text);
            assertTrue(text.contains("TEST DOCUMENT"), text);
            assertTrue(text.contains("Độc lập - Tự do - Hạnh phúc"), text);
        }
    }

    @Test
    void docxExportRemainsReadable() throws Exception {
        ExportResult result = export("DOCX", "NGHI_QUYET");

        assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                result.mediaType().toString());
        assertTrue(result.fileName().endsWith(".docx"));
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(result.bytes()))) {
            assertFalse(document.getBodyElements().isEmpty());
        }
    }

    @Test
    void pdfExportRejectsInvalidDocx() {
        assertThrows(IOException.class, () -> export("PDF", "NGHI_QUYET", true));
    }

    @Test
    void nestedAiBodyIsRenderedIntoBaoCaoDocx() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        NghiQuyetExportService renderer = new NghiQuyetExportService(
                mapper,
                new TemplateSpecParser(mapper));

        String aiJson = """
                {
                  "doanCanCu": "Thực hiện Công văn số 07/BC-UBND.",
                  "cacMuc": [
                    {"code":"I","tieuDeMuc":"BỐI CẢNH / NỘI DUNG CHUYÊN ĐỀ / TÌNH HÌNH TRIỂN KHAI","noiDungChiTiet":"","tieuMuc":[
                      {"code":"1","tieuDeMuc":"Bối cảnh chung","noiDungChiTiet":"Nội dung bối cảnh quý I"},
                      {"code":"2","tieuDeMuc":"Công tác tuyên truyền","noiDungChiTiet":"Nội dung tuyên truyền"}
                    ]},
                    {"code":"II","tieuDeMuc":"KẾT QUẢ THỰC HIỆN","noiDungChiTiet":"","tieuMuc":[
                      {"code":"1","tieuDeMuc":"Kết quả từng lĩnh vực","noiDungChiTiet":"Tổng thu đạt 2,1 tỷ đồng"}
                    ]},
                    {"code":"III","tieuDeMuc":"HẠN CHẾ, KHÓ KHĂN, NGUYÊN NHÂN","noiDungChiTiet":"","tieuMuc":[
                      {"code":"1","tieuDeMuc":"Hạn chế","noiDungChiTiet":"Giải ngân đạt 18 phần trăm"}
                    ]},
                    {"code":"IV","tieuDeMuc":"PHƯƠNG HƯỚNG, MỤC TIÊU, NHIỆM VỤ, GIẢI PHÁP","noiDungChiTiet":"","tieuMuc":[
                      {"code":"1","tieuDeMuc":"Nhiệm vụ trọng tâm","noiDungChiTiet":"Theo dõi thu ngân sách"}
                    ]},
                    {"code":"V","tieuDeMuc":"KIẾN NGHỊ, ĐỀ XUẤT","noiDungChiTiet":"Trên đây là kiến nghị.","tieuMuc":[
                      {"code":"1","tieuDeMuc":"Về tài chính","noiDungChiTiet":"Đề nghị hỗ trợ giải ngân"}
                    ]}
                  ]
                }
                """;

        String templateContent;
        try (var input = new ClassPathResource(
                "ai-resources/topics/BAO_CAO/templates/B/BAO_CAO_CHUYEN_DE_CHINH_SACH_XA_HOI_MOI_TRUONG_DOI_NGOAI.txt")
                .getInputStream()) {
            templateContent = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }

        TemplateDocument.Body body = renderer.parseBodyFromAi(aiJson);
        DocumentFormDTO form = DocumentFormDTO.builder()
                .loaiVanBan("BÁO CÁO")
                .tenVanBan("BÁO CÁO TÌNH HÌNH KINH TẾ - XÃ HỘI QUÝ I 2026")
                .coQuanChuQuan("UBND TỈNH MINH TÂN")
                .coQuanBanHanh("ỦY BAN NHÂN DÂN XÃ MINH TÂN")
                .diaDanh("Minh Tân")
                .soKyHieu("15-CV/TU")
                .nguoiKy("BÍ THƯ")
                .noiNhanBaoCao("UBND tỉnh Minh Tân")
                .build();

        byte[] docxBytes = renderer.renderNghiQuyetDocx(
                form,
                "BAO_CAO",
                "BAO_CAO_CHUYEN_DE_CHINH_SACH_XA_HOI_MOI_TRUONG_DOI_NGOAI",
                templateContent,
                body);

        StringBuilder extracted = new StringBuilder();
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(docxBytes))) {
            for (var paragraph : document.getParagraphs()) {
                extracted.append(paragraph.getText()).append('\n');
            }
            for (var table : document.getTables()) {
                for (var row : table.getRows()) {
                    for (var cell : row.getTableCells()) {
                        extracted.append(cell.getText()).append('\n');
                    }
                }
            }
        }

        String renderedText = extracted.toString();
        assertTrue(renderedText.contains("I. BỐI CẢNH / NỘI DUNG CHUYÊN ĐỀ / TÌNH HÌNH TRIỂN KHAI"), renderedText);
        assertTrue(renderedText.contains("II. KẾT QUẢ THỰC HIỆN"), renderedText);
        assertTrue(renderedText.contains("III. HẠN CHẾ, KHÓ KHĂN, NGUYÊN NHÂN"), renderedText);
        assertTrue(renderedText.contains("IV. PHƯƠNG HƯỚNG, MỤC TIÊU, NHIỆM VỤ, GIẢI PHÁP"), renderedText);
        assertTrue(renderedText.contains("V. KIẾN NGHỊ, ĐỀ XUẤT"), renderedText);
        assertTrue(renderedText.contains("Nội dung bối cảnh quý I"), renderedText);
        assertTrue(renderedText.contains("Tổng thu đạt 2,1 tỷ đồng"), renderedText);
        assertTrue(renderedText.contains("Giải ngân đạt 18 phần trăm"), renderedText);
        assertTrue(renderedText.contains("Theo dõi thu ngân sách"), renderedText);
        assertFalse(renderedText.contains("Thiếu dữ liệu để hoàn thiện mục này."), renderedText);
    }

    @Test
    void aiBodyParsesNestedTieuMucForExport() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        NghiQuyetExportService renderer = new NghiQuyetExportService(
                mapper,
                new TemplateSpecParser(mapper));

        String aiJson = """
                {
                  "cacMuc": [
                    {
                      "code": "I",
                      "tieuDeMuc": "BỐI CẢNH",
                      "noiDungChiTiet": "",
                      "tieuMuc": [
                        {
                          "code": "1",
                          "tieuDeMuc": "Bối cảnh chung",
                          "noiDungChiTiet": "Nội dung bối cảnh"
                        }
                      ]
                    }
                  ]
                }
                """;

        TemplateDocument.Body body = renderer.parseBodyFromAi(aiJson);

        assertNotNull(body);
        assertEquals(1, body.getCacMuc().size());
        assertEquals(1, body.getCacMuc().get(0).getTieuMuc().size());
        assertEquals("Bối cảnh chung", body.getCacMuc().get(0).getTieuMuc().get(0).getTieuDeMuc());
        assertEquals("Nội dung bối cảnh", body.getCacMuc().get(0).getTieuMuc().get(0).getNoiDungChiTiet());
    }
}
