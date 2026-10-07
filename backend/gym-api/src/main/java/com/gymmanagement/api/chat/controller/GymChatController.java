package com.gymmanagement.api.chat.controller;

import com.gymmanagement.api.chat.dto.ChatRequest;
import com.gymmanagement.api.chat.dto.ChatResponse;
import com.gymmanagement.api.chat.service.GymChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chat")
public class GymChatController {
    private final GymChatService chatService;

    public GymChatController(GymChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','TRAINER','MEMBER')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Tư vấn gói tập và thông tin phòng gym")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return chatService.reply(request.message());
    }
}
