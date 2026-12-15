package com.example.backend.ingest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.ask.AiClient;
import com.example.backend.ask.AiRequestRejectedException;
import com.example.backend.ask.AiServiceException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(IngestController.class)
class IngestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiClient aiClient;

    private MockMultipartFile pdf(byte[] content) {
        return new MockMultipartFile("file", "memo.pdf", "application/pdf", content);
    }

    @Test
    @DisplayName("정상 PDF면 200과 파일 이름, 조각 수를 돌려준다")
    void ingestSuccess() throws Exception {
        given(aiClient.ingestPdf(eq("memo.pdf"), any(byte[].class)))
                .willReturn(new IngestResponse("memo.pdf", 2, 5));

        mockMvc.perform(multipart("/api/ingest/pdf").file(pdf("내용".getBytes())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("memo.pdf"))
                .andExpect(jsonPath("$.pages").value(2))
                .andExpect(jsonPath("$.chunks").value(5));
    }

    @Test
    @DisplayName("file 이름으로 안 보내면 400")
    void missingFilePart() throws Exception {
        mockMvc.perform(multipart("/api/ingest/pdf"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("빈 파일이면 400")
    void emptyFile() throws Exception {
        mockMvc.perform(multipart("/api/ingest/pdf").file(pdf(new byte[0])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("빈 파일은 올릴 수 없습니다."));
    }

    @Test
    @DisplayName("AI 서비스가 PDF를 거절하면 그 메시지를 그대로 돌려준다")
    void rejectedByAiService() throws Exception {
        given(aiClient.ingestPdf(any(), any()))
                .willThrow(new AiRequestRejectedException(HttpStatus.BAD_REQUEST, "PDF를 읽지 못했어요"));

        mockMvc.perform(multipart("/api/ingest/pdf").file(pdf("내용".getBytes())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("PDF를 읽지 못했어요"));
    }

    @Test
    @DisplayName("AI 서비스 호출이 실패하면 502")
    void aiServiceDown() throws Exception {
        given(aiClient.ingestPdf(any(), any()))
                .willThrow(new AiServiceException("AI 서비스 호출에 실패했습니다.", null));

        mockMvc.perform(multipart("/api/ingest/pdf").file(pdf("내용".getBytes())))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502));
    }
}
