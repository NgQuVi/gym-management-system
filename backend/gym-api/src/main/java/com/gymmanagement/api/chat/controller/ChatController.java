package com.gymmanagement.api.chat.controller;

import com.gymmanagement.api.chat.dto.ChatRequest;
import com.gymmanagement.api.chat.dto.ChatResponse;
import com.gymmanagement.api.chat.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/chat")
@Tag(name = "AI Chatbot", description = "Chatbot endpoints for members")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MEMBER')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Gửi tin nhắn cho AI Trợ lý")
    public ChatResponse sendMessage(@Valid @RequestBody ChatRequest request, Authentication authentication) {
        UUID accountId = UUID.fromString(authentication.getName());
        String aiReply = chatService.getAiResponse(accountId, request.message());
        return new ChatResponse(aiReply);
    }
}
