package com.swe307.project2.service;

import com.swe307.project2.dto.ChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Yerel Ollama sunucusu (HTTP 11434) ile REST üzerinden haberleşir.
 *
 * Kullanılan uç: POST /api/chat
 *   istek : { "model": "llama3.2:latest", "stream": false,
 *             "messages": [ {role, content}, ... ] }
 *   cevap : { "message": { "role": "assistant", "content": "..." }, ... }
 *
 * LLM'in "hafızası" yoktur: önceki konuşmayı hatırlaması için tüm geçmişi
 * (messages dizisi) HER istekte yeniden göndeririz. Geçmişi tarayıcı tutar.
 */
@Service
public class OllamaChatService {

    private static final Logger log = LoggerFactory.getLogger(OllamaChatService.class);
    private final RestClient client;
    private final String model;
    private final String systemPrompt;

    public OllamaChatService(@Value("${ollama.base-url}") String baseUrl,
                             @Value("${ollama.model}") String model,
                             @Value("${ollama.timeout-seconds}") int timeoutSeconds,
                             @Value("${ollama.system-prompt}") String systemPrompt) {
        SimpleClientHttpRequestFactory rf = new SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(5_000);
        rf.setReadTimeout(timeoutSeconds * 1000);
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(rf).build();
        this.model = model;
        this.systemPrompt = systemPrompt;
    }

    public String getModel() {
        return model;
    }

    /** Konuşma geçmişini Ollama'ya gönderir, asistanın cevabını döner. */
    @SuppressWarnings("unchecked")
    public String chat(List<ChatMessage> history) {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(new ChatMessage("system", systemPrompt));
        messages.addAll(history);

        Map<String, Object> body = Map.of("model", model, "stream", false, "messages", messages);

        try {
            log.info(">>> OLLAMA ISTEK: {}", new ObjectMapper().writeValueAsString(body));
        } catch (Exception ignored) { }

        try {
            Map<String, Object> resp = client.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            log.info(">>> OLLAMA CEVAP: {}", resp);
            Map<String, Object> message = resp == null ? null : (Map<String, Object>) resp.get("message");
            if (message == null || message.get("content") == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Ollama boş cevap döndü");
            }
            return message.get("content").toString();
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Ollama'ya ulaşılamadı. 'ollama serve' çalışıyor mu ve '" + model + "' indirildi mi? (" + e.getMessage() + ")");
        }
    }
}