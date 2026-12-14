package com.example.backend.ask;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Component
public class AiClient {

    private final RestClient restClient;

    public AiClient(@Value("${ai.service.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(60000);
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
}
