package com.nba.player.controller;

import com.actorframework.core.actor.ActorRef;
import com.actorframework.core.actor.ActorSystem;
import com.actorframework.core.communication.ActorRegistry;
import com.actorframework.core.message.Message;
import com.nba.player.actor.PlayerActor;
import com.nba.player.model.Player;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/players")
@RequiredArgsConstructor
public class PlayerController {
    
    private final ActorSystem actorSystem;
    private final ActorRegistry actorRegistry;
    
    @PostMapping("/create")
    public ResponseEntity<Map<String, String>> createPlayer(@RequestBody Player player) {
        String actorId = "player-" + player.getId();
        PlayerActor actor = new PlayerActor(actorId, player);
        ActorRef actorRef = actorSystem.createActor(actor);
        actorRegistry.registerLocalActor(actor.getActorPath(), actorRef);
        
        Map<String, String> response = new HashMap<>();
        response.put("actorId", actorId);
        response.put("path", actor.getActorPath());
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/{actorId}/info")
    public ResponseEntity<Object> getPlayerInfo(@PathVariable String actorId) {
        ActorRef actorRef = actorRegistry.resolveActor("/user/PlayerActor/" + actorId);
        if (actorRef == null) {
            return ResponseEntity.notFound().build();
        }
        
        Message message = new Message("GET_PLAYER_INFO", null, true);
        Object response = actorRef.ask(message, 5000);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/{actorId}/action")
    public ResponseEntity<String> performAction(
            @PathVariable String actorId,
            @RequestBody Map<String, String> request) {
        
        ActorRef actorRef = actorRegistry.resolveActor("/user/PlayerActor/" + actorId);
        if (actorRef == null) {
            return ResponseEntity.notFound().build();
        }
        
        String action = request.get("action");
        Message message = new Message("PERFORM_ACTION", action, false);
        actorRef.tell(message);
        
        return ResponseEntity.accepted().body("Action sent");
    }
    
    @PostMapping("/{actorId}/join-game")
    public ResponseEntity<String> joinGame(@PathVariable String actorId) {
        ActorRef actorRef = actorRegistry.resolveActor("/user/PlayerActor/" + actorId);
        if (actorRef == null) {
            return ResponseEntity.notFound().build();
        }
        
        Message message = new Message("JOIN_GAME", null, true);
        Object response = actorRef.ask(message, 5000);
        return ResponseEntity.ok(response.toString());
    }
}

