package com.api.tca.config.shared;

import com.api.tca.config.security.VoicerHandshake;
import com.api.tca.domain.chat.controller.VoicerHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final VoicerHandler voicerHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(voicerHandler, "/v1/chat/voice")
                .setHandshakeHandler(handshakeHandler())
                .addInterceptors(voicerHandshake()) // Middleware de WebSocket
                .setAllowedOrigins("http://localhost:3000");
    }

    @Bean
    public ServletServerContainerFactoryBean webSocketContainer() {
        var container = new ServletServerContainerFactoryBean();
        container.setMaxBinaryMessageBufferSize(5 * 1024 * 1024);
        container.setMaxTextMessageBufferSize(64 * 1024);
        return container;
    }

    @Bean
    public VoicerHandshake voicerHandshake() {
        return new VoicerHandshake();
    }

    /// O cliente oferece bearer e o token. O DefaultHandshakeHandler percorre os valores oferecidos, na ordem,
    /// e escolhe o primeiro que está na lista dos suportados.
    /// O bearer está, então ele é escolhido e devolvido no cabeçalho Sec-WebSocket-Protocol da resposta.
    @Bean
    public DefaultHandshakeHandler handshakeHandler() {
        DefaultHandshakeHandler handler = new DefaultHandshakeHandler();
        handler.setSupportedProtocols("bearer");
        return handler;
    }
}

