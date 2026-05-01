package com.videoagent.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PipelineWebSocket extends TextWebSocketHandler {

    private final ObjectMapper objectMapper;
    private final Map<Long, Set<WebSocketSession>> projectSessions = new ConcurrentHashMap<>();

    public PipelineWebSocket(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String query = session.getUri() != null ? session.getUri().getQuery() : null;
        if (query != null && query.startsWith("projectId=")) {
            Long projectId = Long.parseLong(query.substring("projectId=".length()));
            projectSessions.computeIfAbsent(projectId, k -> ConcurrentHashMap.newKeySet()).add(session);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        projectSessions.values().forEach(sessions -> sessions.remove(session));
    }

    public void sendProgress(Long projectId, String step, String status, String errorMsg) {
        Map<String, Object> message = Map.of(
                "type", "PROGRESS",
                "projectId", projectId,
                "step", step,
                "status", status,
                "errorMsg", errorMsg != null ? errorMsg : ""
        );
        sendToProject(projectId, message);
    }

    public void sendComplete(Long projectId) {
        Map<String, Object> message = Map.of(
                "type", "COMPLETE",
                "projectId", projectId
        );
        sendToProject(projectId, message);
    }

    private void sendToProject(Long projectId, Map<String, Object> message) {
        Set<WebSocketSession> sessions = projectSessions.get(projectId);
        if (sessions == null) return;

        try {
            String json = objectMapper.writeValueAsString(message);
            TextMessage textMessage = new TextMessage(json);
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    try {
                        session.sendMessage(textMessage);
                    } catch (IOException e) {
                        // ignore
                    }
                }
            }
        } catch (Exception e) {
            // ignore
        }
    }
}
