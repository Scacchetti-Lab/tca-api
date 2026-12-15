package com.api.tca.config.security;

import com.api.tca.domain.chat.enums.Speakers;
import com.api.tca.domain.chat.service.AISessionService;
import com.api.tca.domain.user.service.TokenService;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.InvalidParameterException;
import java.util.*;

@Slf4j
public class VoicerHandshake implements HandshakeInterceptor {

    @Autowired
    private TokenService tokenService;

    @Autowired
    private AISessionService sessionService;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        try {
            var token = request.getHeaders().getFirst("Sec-WebSocket-Protocol");
            if (token == null || !token.trim().startsWith("bearer, "))
                return false;
            var data = tokenService.getSubject(token.trim().split("bearer, ")[1]);

            var uriComp = UriComponentsBuilder.fromUri(request.getURI()).build();
            checkParametersBeforeConnection(uriComp, UUID.fromString(data.id()), attributes);
            attributes.put("userEmail", data.email());
            return true;
        }
        catch (Exception e) {
            log.error(e.getMessage());
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, @Nullable Exception exception) {

    }

    private void checkParametersBeforeConnection(UriComponents component, UUID userId, Map<String, Object> attributes) throws Exception {
        var params = component.getQueryParams();
        if (params.isEmpty())
            throw new InvalidParameterException("Os parâmetros de URL são obrigatórios");

        var speakerParam = params.get("speaker");
        var sessionParam = params.get("sessionId");

        if (speakerParam == null || speakerParam.getFirst().isEmpty())
            throw new InvalidParameterException("Speaker é obrigatório");

        if (Arrays.stream(Speakers.values()).noneMatch(e -> e.name().equals(speakerParam.getFirst().toUpperCase())))
            throw new InvalidParameterException("Speaker é inválido.");

        if (sessionParam != null) {
            var id = UUID.fromString(sessionParam.getFirst());
            if (!sessionService.isSessionFromUser(id, userId))
                throw new InvalidParameterException("Sessão informada não pertence ao usuário");
            attributes.put("sessionId", id);
        }

        attributes.put("speaker", Speakers.valueOf(speakerParam.getFirst().toUpperCase()));
    }

}
