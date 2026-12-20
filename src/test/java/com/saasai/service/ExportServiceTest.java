package com.saasai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saasai.config.DocumentRules;
import com.saasai.dto.ExportResult;
import com.saasai.entity.ChatSession;
import com.saasai.feature.ai.AiTemplateContent;
import com.saasai.feature.ai.AiTemplateService;
import com.saasai.feature.ai.NghiQuyetExportService;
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
import java.util.Optional;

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
    @ValueSource(strings = {"NGHI_QUYET", "BAO_CAO"})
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
}
