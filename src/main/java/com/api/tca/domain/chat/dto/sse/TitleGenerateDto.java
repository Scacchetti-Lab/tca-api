package com.api.tca.domain.chat.dto.sse;

import jakarta.validation.constraints.NotNull;

public record TitleGenerateDto(@NotNull String title) implements VoiceEvent { }
