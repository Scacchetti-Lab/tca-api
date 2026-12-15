package com.api.tca.domain.chat.dto.sse;

import jakarta.validation.constraints.NotNull;

public record TextChunkDto(@NotNull String text) implements VoiceEvent { }
