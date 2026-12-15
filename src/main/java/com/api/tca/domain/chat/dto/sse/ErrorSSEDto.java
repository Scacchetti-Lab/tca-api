package com.api.tca.domain.chat.dto.sse;

import jakarta.validation.constraints.NotNull;

public record ErrorSSEDto(@NotNull String message) implements VoiceEvent { }
