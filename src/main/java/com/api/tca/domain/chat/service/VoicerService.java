package com.api.tca.domain.chat.service;

import com.api.tca.domain.chat.dto.request.NewChatDto;
import com.api.tca.domain.chat.dto.sse.*;
import com.api.tca.domain.chat.entity.AiSessionEntity;
import com.api.tca.domain.chat.enums.AiModel;
import com.api.tca.domain.chat.enums.Speakers;
import com.api.tca.domain.chat.exception.InvalidVoiceEventException;
import com.api.tca.domain.chat.exception.MessageSendFailedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Iterator;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoicerService {
    private final AISessionService sessionService;

    @Qualifier("voicerWebClient")
    private final WebClient webClient;

    private final ObjectMapper mapper;

    public void sendVoiceMessage(byte[] audio, Speakers speaker, String userEmail, UUID sessionId, Consumer<VoiceEvent> onEvent, Consumer<UUID> onSession) {
        var session = sessionService.createOrGetSession(sessionId, new NewChatDto("Transcrevendo...", AiModel.FAST), userEmail);
        onSession.accept(session.getId());

        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("audio", audio).filename("user-audio.webm");
        builder.part("speaker", speaker.toString().toLowerCase());
        if (session.getLastInteractionId() != null)
            builder.part("interact_id", session.getLastInteractionId());

        var multiValueMap = builder.build();
        streamVoiceReply(session, multiValueMap, userEmail, onEvent);
    }

    private void streamVoiceReply(AiSessionEntity session, MultiValueMap<String, HttpEntity<?>> body,
                                  String userEmail, Consumer<VoiceEvent> onEvent) {
        Flux<VoiceEvent> eventFlux = webClient.post()
                .uri("/v1/voice/chatbot")
                .accept(MediaType.TEXT_EVENT_STREAM)
                .body(BodyInserters.fromMultipartData(body))
                .retrieve()
                .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {})
                .timeout(Duration.ofSeconds(90))
                .map(this::toVoiceEvent);

        String userInput = null;
        StringBuilder botReply = new StringBuilder();
        boolean finished = false;
        String errorMessage = null;

        try (Stream<VoiceEvent> events = eventFlux.toStream()) {
            Iterator<VoiceEvent> it = events.iterator();
            while (it.hasNext()) {
                VoiceEvent event = it.next();

                switch (event) {
                    case UserPrompt(String prompt) -> {
                        if (prompt != null && !prompt.isBlank())
                            userInput = prompt;
                    }
                    case TextChunkDto(String text)         -> botReply.append(text);
                    case TitleGenerateDto(String title)    -> sessionService.renameSessionTitle(session.getId(), userEmail, title);
                    case InteractDoneDto(String interactId) -> {
                        sessionService.saveVoiceChatMessage(session, userInput, botReply.toString(), interactId, userEmail);
                        finished = true;
                    }
                    case ErrorSSEDto(String message) -> errorMessage = message;
                    case BotAudioChunkDto _                -> { /* nada a salvar */ }
                }

                onEvent.accept(event);
            }
        }

        if (!finished) {
            throw new MessageSendFailedException(errorMessage != null ? errorMessage : "Falha ao gerar conversa com chatbot por voz!");
        }
    }

    private VoiceEvent toVoiceEvent(ServerSentEvent<String> event) {
        if (event.event() == null) {
            throw new InvalidVoiceEventException("Evento inválido para processamento");
        }
        return switch (event.event()) {
            case "user"  -> mapper.readValue(event.data(), UserPrompt.class);
            case "text"  -> mapper.readValue(event.data(), TextChunkDto.class);
            case "audio" -> mapper.readValue(event.data(), BotAudioChunkDto.class);
            case "title" -> mapper.readValue(event.data(), TitleGenerateDto.class);
            case "error" -> mapper.readValue(event.data(), ErrorSSEDto.class);
            case "done"  -> mapper.readValue(event.data(), InteractDoneDto.class);
            default      -> throw new InvalidVoiceEventException(event.event());
        };
    }
}
