package kh.rechargetech.mmm.support.websocket;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import kh.rechargetech.mmm.member.model.vo.Member;
import tools.jackson.databind.ObjectMapper;

@Component
public class SupportChatHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 접속 중인 모든 상담사(관리자) 세션
    private final Set<WebSocketSession> adminSessions = ConcurrentHashMap.newKeySet();
    // 대기 중인 고객 세션 (순서 보장을 위해 LinkedHashMap 사용)
    private final Map<String, WebSocketSession> waitingClients = Collections.synchronizedMap(new LinkedHashMap<>());
    // 매칭된 1:1 방 (clientSessionId <-> adminSessionId)
    private final Map<String, WebSocketSession> clientToAdmin = new ConcurrentHashMap<>();
    private final Map<String, WebSocketSession> adminToClient = new ConcurrentHashMap<>();
    // 고객별 문의 카테고리 저장
    private final Map<String, String> clientCategories = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Member loginUser = (Member) session.getAttributes().get("loginUser");
        if (loginUser == null) {
            session.close();
            return;
        }

        if ("Y".equals(loginUser.getIsAdmin())) {
            adminSessions.add(session);
            broadcastWaitingList(); // 관리자가 접속하면 현재 대기열 즉시 전송
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Member loginUser = (Member) session.getAttributes().get("loginUser");
        if (loginUser == null) return;

        Map<String, Object> payload = objectMapper.readValue(message.getPayload(), Map.class);
        String type = (String) payload.get("type");
        String timeStr = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));

        switch (type) {
            // 1. 고객이 상담 요청
            case "REQUEST_CHAT": {
                String category = (String) payload.getOrDefault("category", "일반 문의");
                clientCategories.put(session.getId(), category);
                waitingClients.put(session.getId(), session);
                broadcastWaitingList();
                break;
            }

            // 2. 상담사가 대기 중인 고객 수락
            case "ACCEPT_CHAT": {
                String targetClientId = (String) payload.get("clientId");
                WebSocketSession clientSession = waitingClients.remove(targetClientId);

                if (clientSession != null && clientSession.isOpen()) {
                    clientToAdmin.put(clientSession.getId(), session);
                    adminToClient.put(session.getId(), clientSession);

                    Member clientUser = (Member) clientSession.getAttributes().get("loginUser");
                    String category = clientCategories.getOrDefault(clientSession.getId(), "일반 문의");

                    // 고객에게 연결 완료 알림
                    sendJson(clientSession, Map.of(
                        "type", "CHAT_CONNECTED",
                        "partnerName", loginUser.getNickName() + " 상담사",
                        "time", timeStr
                    ));

                    // 상담사에게 연결 완료 알림
                    sendJson(session, Map.of(
                        "type", "CHAT_CONNECTED",
                        "partnerName", clientUser.getNickName(),
                        "partnerNo", clientUser.getMemberNo(),
                        "category", category,
                        "time", timeStr
                    ));

                    broadcastWaitingList(); // 남은 대기자 순번 갱신
                }
                break;
            }

            // 3. 실시간 채팅 메시지 전송
            case "MESSAGE": {
                String text = (String) payload.get("text");
                WebSocketSession partner = getPartner(session);
                if (partner != null && partner.isOpen()) {
                    sendJson(partner, Map.of(
                        "type", "MESSAGE",
                        "senderName", loginUser.getNickName(),
                        "text", text,
                        "time", timeStr
                    ));
                }
                break;
            }

            // 4. 입력 중(...) 상태 전달
            case "TYPING": {
                boolean isTyping = (Boolean) payload.getOrDefault("isTyping", false);
                WebSocketSession partner = getPartner(session);
                if (partner != null && partner.isOpen()) {
                    sendJson(partner, Map.of(
                        "type", "TYPING",
                        "senderName", loginUser.getNickName(),
                        "isTyping", isTyping
                    ));
                }
                break;
            }

            // 5. 상담 종료
            case "END_CHAT": {
                WebSocketSession partner = getPartner(session);
                cleanupMatch(session);
                if (partner != null && partner.isOpen()) {
                    sendJson(partner, Map.of(
                        "type", "CHAT_ENDED",
                        "endedBy", loginUser.getNickName(),
                        "time", timeStr
                    ));
                }
                break;
            }

            // 6. 고객의 별점 피드백 전달
            case "RATING": {
                int score = (int) payload.get("score");
                // 접속 중인 모든 상담사에게 별점 알림 전송
                for (WebSocketSession admin : adminSessions) {
                    sendJson(admin, Map.of(
                        "type", "RATING_RECEIVED",
                        "clientName", loginUser.getNickName(),
                        "score", score
                    ));
                }
                break;
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        adminSessions.remove(session);
        boolean wasWaiting = (waitingClients.remove(session.getId()) != null);
        clientCategories.remove(session.getId());

        WebSocketSession partner = getPartner(session);
        cleanupMatch(session);

        if (partner != null && partner.isOpen()) {
            sendJson(partner, Map.of(
                "type", "CHAT_ENDED",
                "endedBy", "상대방(연결 종료)",
                "time", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            ));
        }

        if (wasWaiting) {
            broadcastWaitingList();
        }
    }

    private WebSocketSession getPartner(WebSocketSession session) {
        WebSocketSession admin = clientToAdmin.get(session.getId());
        if (admin != null) return admin;
        return adminToClient.get(session.getId());
    }

    private void cleanupMatch(WebSocketSession session) {
        WebSocketSession admin = clientToAdmin.remove(session.getId());
        if (admin != null) adminToClient.remove(admin.getId());

        WebSocketSession client = adminToClient.remove(session.getId());
        if (client != null) clientToAdmin.remove(client.getId());
    }

    // 대기열 목록을 상담사들에게 브로드캐스트하고, 각 대기자에게 본인 대기 순번 알림
    private void broadcastWaitingList() throws Exception {
        List<Map<String, Object>> queueInfo = new ArrayList<>();
        int order = 1;

        synchronized (waitingClients) {
            for (Map.Entry<String, WebSocketSession> entry : waitingClients.entrySet()) {
                WebSocketSession client = entry.getValue();
                if (!client.isOpen()) continue;

                Member m = (Member) client.getAttributes().get("loginUser");
                String cat = clientCategories.getOrDefault(client.getId(), "일반 문의");

                queueInfo.add(Map.of(
                    "clientId", client.getId(),
                    "nickname", m.getNickName(),
                    "memberNo", m.getMemberNo(),
                    "category", cat,
                    "order", order
                ));

                // 각 대기자에게 현재 내 대기 순번 전송
                sendJson(client, Map.of(
                    "type", "QUEUE_UPDATE",
                    "order", order
                ));
                order++;
            }
        }

        // 모든 상담사에게 대기열 목록 전송
        for (WebSocketSession admin : adminSessions) {
            if (admin.isOpen()) {
                sendJson(admin, Map.of(
                    "type", "WAITING_LIST",
                    "list", queueInfo
                ));
            }
        }
    }

    private void sendJson(WebSocketSession session, Map<String, Object> data) throws Exception {
        synchronized (session) {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(data)));
            }
        }
    }
}
