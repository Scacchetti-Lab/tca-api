package com.api.tca.domain.chat.dto.sse;

import jakarta.validation.constraints.NotNull;

public record UserPrompt(@NotNull String prompt) implements VoiceEvent { }
