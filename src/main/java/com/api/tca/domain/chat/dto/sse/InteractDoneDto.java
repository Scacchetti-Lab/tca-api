package com.api.tca.domain.chat.dto.sse;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record InteractDoneDto(@JsonProperty("interaction_id") @NotNull String interaction_id) implements VoiceEvent { }
