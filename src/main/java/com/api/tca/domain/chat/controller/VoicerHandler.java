package com.api.tca.domain.chat.controller;

import com.api.tca.domain.chat.dto.sse.*;
import com.api.tca.domain.chat.enums.Speakers;
import com.api.tca.domain.chat.service.AISessionService;
import com.api.tca.domain.chat.service.VoicerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import tools.jackson.databind.ObjectMapper;
import java.util.concurrent.atomic.AtomicBoolean;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
public class VoicerHandler extends BinaryWebSocketHandler {

    private final VoicerService voicerService;
    private final ObjectMapper mapper;

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<String, WebSocketSession> safeSessions = new ConcurrentHashMap<>();
    private final Set<String> busy = ConcurrentHashMap.newKeySet();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        safeSessions.put(session.getId(),
                new ConcurrentWebSocketSessionDecorator(session, 10_000, 512 * 1024));
        log.info("Voice connection established: {}", session.getId());
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession raw, BinaryMessage message) throws Exception {
        var session = safeSessions.get(raw.getId());
        if (session == null) return;

        if (!busy.add(raw.getId())) {
            send(session, Map.of("type", "error", "data", Map.of("message", "Aguarde a resposta terminar")));
            return;
        }
        try {
            var attrs = raw.getAttributes();
            var userEmail = attrs.get("userEmail").toString();
            var speaker = (Speakers) attrs.get("speaker");
            var sessionId = (UUID) attrs.get("sessionId");


            var payload = message.getPayload();
            var audio = new byte[payload.remaining()];
            payload.get(audio);

            executor.submit(() -> {
               var errorSent = new AtomicBoolean(false);
               try {
                   Consumer<UUID> consumerSession = (id -> {
                       attrs.put("sessionId", id);
                       send(session, Map.of("type", "session", "data", Map.of("sessionId", id)));
                   });

                   Consumer<VoiceEvent> consumerEvent = (event -> {
                       if (event instanceof ErrorSSEDto)
                           errorSent.set(true);

                       send(session, Map.of("type", typeOf(event), "data", event));
                   });

                   voicerService.sendVoiceMessage(audio, speaker, userEmail, sessionId, consumerEvent, consumerSession);
               }
               catch (Exception e) {
                    log.error("Falha no chat de voz", e);
                    if (!errorSent.get())
                        send(session, Map.of("type", "error", "data", Map.of("message", "Falha ao processar a fala")));
               }
               finally {
                   busy.remove(raw.getId());
               }
            });
        }
        catch (Exception e) {
            busy.remove(raw.getId());
            log.warn("Falha no chat de voz", e);
            send(session, Map.of("type", "error", "data", Map.of("message", "Falha ao processar a fala")));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        safeSessions.remove(session.getId());
        busy.remove(session.getId());
    }

    private static String typeOf(VoiceEvent event) {
        return switch (event) {
            case UserPrompt _ -> "user";
            case TextChunkDto _ -> "text";
            case BotAudioChunkDto _ -> "audio";
            case TitleGenerateDto _ -> "title";
            case ErrorSSEDto _ -> "error";
            case InteractDoneDto _ -> "done";
        };
    }

    private void send(WebSocketSession session, Object payload) {
        try {
            session.sendMessage(new TextMessage(mapper.writeValueAsString(payload)));
        }
        catch (Exception e) {
            log.warn("Não foi possível enviar ao cliente: {}", e.getMessage());
        }
    }

}