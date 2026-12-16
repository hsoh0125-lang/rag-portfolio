package com.example.backend.ask;

import com.example.backend.ingest.IngestResponse;
import com.example.backend.ingest.SourceInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

@Component
public class AiClient {

    private final RestClient restClient;

    public AiClient(@Value("${ai.service.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(120000);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public AskResponse ask(String question) {
        try {
            AskResponse response = restClient.post()
                    .uri("/ask")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("question", question))
                    .retrieve()
                    .body(AskResponse.class);
            if (response == null) {
                throw new AiServiceException("AI 서비스가 빈 응답을 보냈습니다.", null);
            }
            return response;
        } catch (RestClientException e) {
            throw new AiServiceException("AI 서비스 호출에 실패했습니다.", e);
        }
    }

    public IngestResponse ingestPdf(String filename, byte[] data) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("file", new ByteArrayResource(data) {
            @Override
            public String getFilename() {
                return filename;
            }
        });
        try {
            IngestResponse response = restClient.post()
                    .uri("/ingest/pdf")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(parts)
                    .retrieve()
                    .body(IngestResponse.class);
            if (response == null) {
                throw new AiServiceException("AI 서비스가 빈 응답을 보냈습니다.", null);
            }
            return response;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().is4xxClientError()) {
                HttpStatus status = HttpStatus.resolve(e.getStatusCode().value());
                throw new AiRequestRejectedException(
                        status != null ? status : HttpStatus.BAD_REQUEST, detailOf(e));
            }
            throw new AiServiceException("AI 서비스 호출에 실패했습니다.", e);
        } catch (RestClientException e) {
            throw new AiServiceException("AI 서비스 호출에 실패했습니다.", e);
        }
    }

    public List<SourceInfo> sources() {
        try {
            List<SourceInfo> response = restClient.get()
                    .uri("/sources")
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<SourceInfo>>() {});
            if (response == null) {
                throw new AiServiceException("AI 서비스가 빈 응답을 보냈습니다.", null);
            }
            return response;
        } catch (RestClientException e) {
            throw new AiServiceException("AI 서비스 호출에 실패했습니다.", e);
        }
    }

    private String detailOf(RestClientResponseException e) {
        try {
            Map<?, ?> body = e.getResponseBodyAs(Map.class);
            if (body != null && body.get("detail") instanceof String detail) {
                return detail;
            }
        } catch (RuntimeException ignored) {
            // 본문을 못 읽으면 아래 기본 메시지를 쓴다
        }
        return "요청을 처리할 수 없습니다.";
    }
}
