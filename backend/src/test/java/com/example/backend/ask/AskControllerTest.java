package com.example.backend.ask;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AskController.class)
class AskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiClient aiClient;

    @Test
    @DisplayName("정상 질문이면 200과 답변, 근거를 돌려준다")
    void askSuccess() throws Exception {
        AskResponse fake = new AskResponse("도커는 컨테이너 도구입니다.",
                List.of(new AskResponse.Source("docker.txt", 1, 0.8123, "도커는 ...")));
        given(aiClient.ask("도커가 뭐야?")).willReturn(fake);

        mockMvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"도커가 뭐야?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("도커는 컨테이너 도구입니다."))
                .andExpect(jsonPath("$.sources[0].source").value("docker.txt"))
                .andExpect(jsonPath("$.sources[0].chunk_index").value(1));
    }

    @Test
    @DisplayName("질문이 비어 있으면 400")
    void askBlank() throws Exception {
        mockMvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("질문이 500자를 넘으면 400")
    void askTooLong() throws Exception {
        String longQuestion = "가".repeat(501);

        mockMvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"" + longQuestion + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("AI 서비스 호출이 실패하면 502와 기존 에러 모양으로 응답한다")
    void askAiServiceDown() throws Exception {
        given(aiClient.ask("도커가 뭐야?"))
                .willThrow(new AiServiceException("AI 서비스 호출에 실패했습니다.", null));

        mockMvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"도커가 뭐야?\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.error").value("Bad Gateway"));
    }
}
