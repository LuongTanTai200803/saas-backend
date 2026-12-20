package com.saasai.service;

import com.saasai.admin.AdminService;
import com.saasai.dto.FileMetadataResponseDTO;
import com.saasai.entity.AdminPackageConfig;
import com.saasai.entity.ChatSession;
import com.saasai.entity.FileMetadata; // 🎯 ĐÃ SỬA
import com.saasai.entity.User;

import com.saasai.extractor.ExtractResult;
import com.saasai.normalizer.TextNormalizer;
import com.saasai.repository.ChatSessionFileRepository;
import com.saasai.repository.ChatSessionRepository;
import com.saasai.repository.FileMetadataRepository;
import com.saasai.repository.UserRepository;
import com.saasai.storage.StorageService;
import com.saasai.repository.redis.FileNormalizedTextRedisRepository;
import com.saasai.service.ChatSessionFileService;
import com.saasai.service.FileExtractionService;
import com.saasai.service.TemplateProcessingService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.saasai.repository.redis.FileNormalizedTextRedisRepository;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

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
    private TemplateProcessingService templateProcessingService;

    @InjectMocks
    private FileService fileService;

    @Mock
    private FileNormalizedTextRedisRepository fileTextRedisRepository;

    @TempDir
    Path tempDir;

    private User currentUser;
    private final String testUserId = "user-uuid-10293"; // 🎯 ĐÃ SỬA

    @BeforeEach
    void setUp() throws java.io.IOException {
        ReflectionTestUtils.setField(fileService, "storageBaseUrl", tempDir.toUri().toString());
        ReflectionTestUtils.setField(fileService, "objectMapper", new com.fasterxml.jackson.databind.ObjectMapper());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(testUserId, null);
        authentication.setDetails("user@example.com");
        SecurityContextHolder.getContext().setAuthentication(authentication);

        AdminPackageConfig freePackage = AdminPackageConfig.builder()
                .packageType("FREE")
                .price(0L)
                .creditLimit(0.0)
                .storageQuotaMb(100L)
                .allowedFileTypes("[\"pdf\",\"docx\",\"txt\"]")
                .build();

        currentUser = User.builder()
                .userId(testUserId) // 🎯 ĐÃ SỬA
                .email("user@example.com")
                .fullName("Nguyễn Văn A")
                .adminPackageConfig(freePackage) // 🎯 ĐÃ SỬA
                .build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(currentUser));
        lenient().when(adminService.getPackageConfig("FREE")).thenReturn(freePackage);
        lenient().when(fileUploadRepository.sumFileSizeByUserId(testUserId)).thenReturn(0L); // 🎯 ĐÃ SỬA
        ChatSession session = ChatSession.builder().sessionId(501).build();
        lenient().when(chatSessionRepository.findBySessionUuidAndUser_UserId("SESSION", testUserId))
                .thenReturn(Optional.of(session));
        lenient().when(chatSessionFileRepository.findBySessionAndUserAndContentHash(
                anyInt(), eq(testUserId), anyString())).thenReturn(Optional.empty());
        lenient().when(storageService.getFilePath(anyString())).thenReturn(tempDir.resolve("stored.pdf"));
        lenient().when(fileExtractionService.extract(any(Path.class), anyString()))
                .thenReturn(ExtractResult.builder()
                        .rawText("Test document content with enough text to normalize for this unit test.")
                        .build());
        lenient().when(textNormalizer.normalize(anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void uploadFileShouldThrowWhenFileIsEmpty() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> fileService.uploadFile(file, "LEGAL", "SESSION", ""), "");

        assertTrue(exception.getMessage().contains("trống"));
    }

    @Test
    void uploadFileShouldThrowWhenExtensionIsInvalid() {
        MockMultipartFile file = new MockMultipartFile("file", "malware.exe", "application/octet-stream",
                "abc".getBytes());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> fileService.uploadFile(file, "LEGAL", "SESSION", ""), "");

        assertTrue(exception.getMessage().contains("không hỗ trợ file .exe"));
    }

    @Test
    void uploadFileShouldSaveMetadataAndReturnDto() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf",
                "mock-content".getBytes());

        User mockUser = User.builder()
                .userId(testUserId) // Hệ String UUID
                .fullName("Nguyễn Văn A")
                .build();

        when(storageService.storeFile(any(), anyString())).thenReturn(tempDir.resolve("test.pdf").toString());
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(mockUser));
        when(fileUploadRepository.save(any(FileMetadata.class))).thenAnswer(invocation -> {
            FileMetadata upload = invocation.getArgument(0);
            upload.setFileId("file-uuid-15");
            upload.setUploadedAt(LocalDateTime.now());

            return upload;
        });

        FileMetadataResponseDTO response = fileService.uploadFile(file, "LEGAL", "SESSION", "");

        ArgumentCaptor<FileMetadata> captor = ArgumentCaptor.forClass(FileMetadata.class);
        verify(fileUploadRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        java.util.List<FileMetadata> savedFiles = captor.getAllValues();
        FileMetadata saved = savedFiles.get(savedFiles.size() - 1);

        assertEquals(testUserId, saved.getUser() != null ? saved.getUser().getUserId() : null);
        assertEquals("test.pdf", saved.getFileName());
        assertEquals(FileMetadata.FileCategory.LEGAL, saved.getCategory()); //
        verify(storageService).storeFile(any(), anyString());
        assertEquals("file-uuid-15", response.getFileId()); //
        assertEquals("Nguyễn Văn A", response.getUploadedBy());
    }
}