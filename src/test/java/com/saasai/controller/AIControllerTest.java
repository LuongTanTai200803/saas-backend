package com.saasai.controller;

import com.saasai.entity.User;
import com.saasai.feature.ai.AiCompletionRequestDTO;
import com.saasai.feature.ai.AiCompletionService;
import com.saasai.feature.ai.AiController;
import com.saasai.feature.ai.AiProviderResultDTO;
import com.saasai.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AIControllerTest {

    private static final String USER_ID = "user-uuid-10293";

    @Mock
    private UserService userService;

    @Mock
    private AiCompletionService aiCompletionService;

    @InjectMocks
    private AiController aiController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(aiController, "userService", userService);
        mockMvc = MockMvcBuilders.standaloneSetup(aiController).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(USER_ID, null));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void completionsShouldReturnProviderResult() throws Exception {
        User user = User.builder().userId(USER_ID).build();
        AiProviderResultDTO result = AiProviderResultDTO.builder()
                .content("generated content")
                .model("test-model")
                .finishReason("stop")
                .promptTokens(10)
                .completionTokens(20)
                .totalTokens(30)
                .build();

        when(userService.getUserById(USER_ID)).thenReturn(user);
        when(aiCompletionService.complete(eq(user), any(AiCompletionRequestDTO.class)))
                .thenReturn(result);

        mockMvc.perform(post("/api/v1/ai/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sessionUuid":"session-1","userText":"Rewrite this","model":"test-model","fileId":[]}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").value("generated content"))
                .andExpect(jsonPath("$.data.model").value("test-model"));

        verify(aiCompletionService).complete(eq(user), any(AiCompletionRequestDTO.class));
    }
}