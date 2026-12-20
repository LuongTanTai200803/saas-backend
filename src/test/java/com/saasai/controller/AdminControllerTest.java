package com.saasai.controller;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.saasai.admin.AdminPackageDTO;
import com.saasai.admin.AdminPackageUpdateDTO;
import com.saasai.admin.AdminService;
import com.saasai.admin.PackageAdminController;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private AdminService adminService;

    @InjectMocks
    private PackageAdminController adminController;
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(adminController).build();
        when(adminService.upsertPackageConfig(eq("PROFESSIONAL"), any(AdminPackageUpdateDTO.class)))
                .thenReturn(new AdminPackageDTO(
                        1L, "PROFESSIONAL", "SUBSCRIPTION", 199000L, 100.0, 30,
                        null, 100L, null, null, null, null, null));
    }

    @Test
    void updatePackageShouldReturnSuccess() throws Exception {
        mockMvc.perform(put("/api/v1/admin/packages/PROFESSIONAL")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "price", 199000,
                        "creditLimit", 100,
                        "allowedFileTypes", "pdf,docx"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Updated"))
                .andExpect(jsonPath("$.statusCode").value(200));
    }

}
