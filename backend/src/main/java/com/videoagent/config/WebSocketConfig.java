package com.videoagent.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import com.videoagent.websocket.PipelineWebSocket;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final PipelineWebSocket pipelineWebSocket;

    public WebSocketConfig(PipelineWebSocket pipelineWebSocket) {
        this.pipelineWebSocket = pipelineWebSocket;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(pipelineWebSocket, "/ws/pipeline")
                .setAllowedOrigins("*");
    }
}
