package com.api.tca.domain.chat.dto.sse;

public sealed interface VoiceEvent
        permits BotAudioChunkDto, ErrorSSEDto, TextChunkDto, TitleGenerateDto, InteractDoneDto, UserPrompt {
}
