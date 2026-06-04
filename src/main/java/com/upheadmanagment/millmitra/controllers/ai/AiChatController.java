/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.ai;

import com.upheadmanagment.millmitra.ai.config.AiFeatureKeys;
import com.upheadmanagment.millmitra.ai.service.AiChatService;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.core.ConditionalOnFeature;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.ai.ChatRequestDTO;
import com.upheadmanagment.millmitra.dto.request_response.ai.ChatResponseDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Mill Mitra AI chatbot — natural-language queries over mill data (read-only SQL + OpenAI).
 *
 * <p>POST {@code /api/v1/mill-mitra/ai/chat}</p>
 * <p>Uses the same MySQL datasource as the Spring Boot application.</p>
 */
@RestController
@RequestMapping(BaseController.BASE_URL + "/ai")
@RequiredArgsConstructor
@ConditionalOnFeature(AiFeatureKeys.CHAT_ENABLED)
public class AiChatController {

    private final AiChatService aiChatService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/chat")
    @TrackFeature("AI_CHAT")
    public ResponseEntity<GlobalResponse<ChatResponseDTO>> chat(@RequestBody @Valid ChatRequestDTO request) throws AppException {
        ChatResponseDTO result = aiChatService.chat(request.getQuery(), request.getSessionId());
        GlobalResponse<ChatResponseDTO> response = GlobalResponse.of(
                HttpStatus.OK.value(),
                result,
                massagesUtil.languageProcess("AiChatService.success.message", null)
        );
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/chat/session")
    @TrackFeature("AI_CHAT_SESSION_CLEAR")
    public ResponseEntity<GlobalResponse<Void>> clearSession(@RequestParam(name = "sessionId") String sessionId) {
        aiChatService.clearSession(sessionId);
        GlobalResponse<Void> response = GlobalResponse.of(
                HttpStatus.OK.value(),
                null,
                massagesUtil.languageProcess("AiChatService.sessionCleared.message", null)
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<GlobalResponse<Map<String, String>>> health() {
        return ResponseEntity.ok(GlobalResponse.of(
                HttpStatus.OK.value(),
                Map.of("status", "ok", "message", "Mill Mitra AI is available."),
                massagesUtil.languageProcess("global.success.message", null)
        ));
    }
}
