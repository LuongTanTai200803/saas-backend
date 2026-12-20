package com.saasai.service;

import com.saasai.admin.AdminService;
import com.saasai.entity.AdminPackageConfig;
import com.saasai.entity.ChatSession;
import com.saasai.entity.FileMetadata;
import com.saasai.entity.User;
import com.saasai.repository.FileMetadataRepository;
import com.saasai.repository.ChatSessionRepository;
import com.saasai.repository.ChatSessionFileRepository;
import com.saasai.repository.UserRepository;
import com.saasai.repository.redis.FileNormalizedTextRedisRepository;
import com.saasai.extractor.ExtractResult;
import com.saasai.service.ChatSessionFileService;
import com.saasai.service.FileExtractionService;
import com.saasai.service.TemplateProcessingService;
import com.saasai.normalizer.TextNormalizer;
import com.saasai.storage.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doAnswer;

class FileServiceQuotaTest {
    @Mock
    private FileMetadataRepository fileUploadRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AdminService adminService;

    @Mock
    private StorageService storageService;

    @Mock
    private ChatSessionRepository chatSessionRepository;

    @Mock
    private ChatSessionFileRepository chatSessionFileRepository;

    @Mock
    private ChatSessionFileService chatSessionFileService;

    @Mock
    private FileExtractionService fileExtractionService;

    @Mock
    private TextNormalizer textNormalizer;

    @Mock
    private FileNormalizedTextRedisRepository fileTextRedisRepository;

    @Mock
    private TemplateProcessingService templateProcessingService;

    @InjectMocks
    private FileService fileService;

    private User user;
    private final String testUserId = "user-uuid-1"; // 🎯 ĐÃ SỬA

    @BeforeEach
    void setUp() throws IOException {
        MockitoAnnotations.openMocks(this);
        org.springframework.test.util.ReflectionTestUtils.setField(
                fileService,
                "objectMapper",
                new com.fasterxml.jackson.databind.ObjectMapper());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(testUserId, null);
        authentication.setDetails("test@example.com");
        SecurityContextHolder.getContext().setAuthentication(authentication);

        AdminPackageConfig freePackage = AdminPackageConfig.builder()
                .packageType("FREE")
                .price(0L)
                .storageQuotaMb(1L)
                .allowedFileTypes("[\"pdf\",\"docx\",\"txt\"]")
                .build();

        user = User.builder()
                .userId(testUserId) // 🎯 ĐÃ SỬA
                .email("test@example.com")
                .fullName("Test User")
                .adminPackageConfig(freePackage) // 🎯 ĐÃ SỬA: Gán qua Object liên kết ngoại
                .build();

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(adminService.getPackageConfig("FREE")).thenReturn(freePackage);
        when(fileUploadRepository.sumFileSizeByUserId(testUserId)).thenReturn(900L * 1024L); // 🎯 ĐÃ SỬA
        ChatSession session = ChatSession.builder().sessionId(501).build();
        when(chatSessionRepository.findBySessionUuidAndUser_UserId("SESSION", testUserId))
                .thenReturn(Optional.of(session));
        when(chatSessionFileRepository.findBySessionAndUserAndContentHash(
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.eq(testUserId), anyString()))
                .thenReturn(Optional.empty());
        when(storageService.storeFile(org.mockito.ArgumentMatchers.any(), anyString()))
                .thenReturn("/tmp/document.pdf");
        when(storageService.getFilePath(anyString())).thenReturn(Path.of("/tmp/document.pdf"));
        when(fileExtractionService.extract(org.mockito.ArgumentMatchers.any(), anyString()))
                .thenReturn(ExtractResult.builder().rawText("Test document content with enough text to normalize.")
                        .build());
        when(textNormalizer.normalize(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void uploadFile_shouldRejectWhenStorageQuotaExceeded() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "document.pdf", "application/pdf", new byte[300 * 1024]);

        assertThatThrownBy(() -> fileService.uploadFile(file, "INPUT_DIRECTIVE", "SESSION", ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Vượt quá hạn mức lưu trữ");
    }

    @Test
    void uploadFile_shouldUseDefaultQuotaWhenConfigQuotaMissing() throws IOException {
        AdminPackageConfig missingQuotaPackage = AdminPackageConfig.builder().packageType("FREE").price(0L)
                .creditLimit(0.0).storageQuotaMb(null)
                .allowedFileTypes("[\"pdf\",\"docx\",\"txt\"]").build();
        user.setAdminPackageConfig(missingQuotaPackage);

        when(adminService.getPackageConfig("FREE")).thenReturn(missingQuotaPackage);
        when(storageService.storeFile(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyString()))
                .thenReturn("/tmp/document.pdf");

        doAnswer(invocation -> {
            FileMetadata upload = invocation.getArgument(0);
            upload.setFileId("file-uuid-generations"); // 🎯 ĐÃ SỬA: id dạng String
            upload.setUploadedAt(LocalDateTime.now());
            return upload;
        }).when(fileUploadRepository).save(org.mockito.ArgumentMatchers.any(FileMetadata.class));

        MockMultipartFile file = new MockMultipartFile("file", "document.pdf", "application/pdf", new byte[300 * 1024]);

        assertThatNoException().isThrownBy(() -> fileService.uploadFile(file, "INPUT_DIRECTIVE", "SESSION", ""));
    }
}