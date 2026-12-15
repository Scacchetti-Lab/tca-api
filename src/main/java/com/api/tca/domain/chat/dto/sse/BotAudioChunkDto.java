package com.api.tca.domain.chat.dto.sse;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record  BotAudioChunkDto(@JsonProperty("bot_audio") @NotNull String botAudio) implements VoiceEvent { }
