package com.swe307.project2.dto;

/** Ollama /api/chat mesaj formatı. role: "system" | "user" | "assistant" */
public record ChatMessage(String role, String content) {
}
