package com.example.backend.ingest;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.ask.AiClient;
import com.example.backend.ask.AiServiceException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SourceController.class)
class SourceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiClient aiClient;

    @Test
    @DisplayName("문서 목록을 200과 함께 돌려준다")
    void sources() throws Exception {
        given(aiClient.sources()).willReturn(List.of(
                new SourceInfo("docker.txt", 2),
                new SourceInfo("포장명세서.pdf", 6)));

        mockMvc.perform(get("/api/sources"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].source").value("docker.txt"))
                .andExpect(jsonPath("$[1].chunks").value(6));
    }

    @Test
    @DisplayName("AI 서비스 호출이 실패하면 502")
    void sourcesAiServiceDown() throws Exception {
        given(aiClient.sources())
                .willThrow(new AiServiceException("AI 서비스 호출에 실패했습니다.", null));

        mockMvc.perform(get("/api/sources"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502));
    }
}
