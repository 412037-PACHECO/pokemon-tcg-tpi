package com.tpi.pokemontcg.game.api;

import com.tpi.pokemontcg.game.service.GameActionRequest;
import com.tpi.pokemontcg.game.service.GameService;
import com.tpi.pokemontcg.game.service.GameView;
import java.util.UUID;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class GameWebSocketController {
    private final GameService service;
    private final SimpMessagingTemplate messaging;
    public GameWebSocketController(GameService service, SimpMessagingTemplate messaging) { this.service = service; this.messaging = messaging; }
    @MessageMapping("/game/{gameId}/action")
    public void action(@DestinationVariable UUID gameId, GameActionRequest request) {
        service.action(gameId, request);
        messaging.convertAndSend("/topic/game/" + gameId + "/state", service.publicView(gameId));
        service.participantIds(gameId).forEach(playerId ->
                messaging.convertAndSendToUser(playerId.toString(), "/queue/game/" + gameId + "/state", service.view(gameId, playerId)));
    }
}
