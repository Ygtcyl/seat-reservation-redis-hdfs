package com.swe307.project2.controller;

import com.swe307.project2.dto.ChatMessage;
import com.swe307.project2.service.OllamaChatService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/** POST /api/chat  { "messages": [ {role, content}, ... ] }  ->  { "reply": "...", "model": "...", "ms": 1234 } */
@RestController
@RequestMapping("/api")
public class ChatController {

    public record ChatRequest(List<ChatMessage> messages) {}

    private final OllamaChatService chat;

    public ChatController(OllamaChatService chat) {
        this.chat = chat;
    }

    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestBody ChatRequest req) {
        if (req == null || req.messages() == null || req.messages().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mesaj listesi boş olamaz");
        }
        long t0 = System.currentTimeMillis();
        String reply = chat.chat(req.messages());
        return Map.of("reply", reply, "model", chat.getModel(), "ms", System.currentTimeMillis() - t0);
    }
}
