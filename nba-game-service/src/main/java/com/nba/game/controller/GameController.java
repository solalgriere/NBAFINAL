package com.nba.game.controller;

import com.actorframework.core.actor.ActorRef;
import com.actorframework.core.actor.ActorSystem;
import com.actorframework.core.communication.ActorRegistry;
import com.actorframework.core.message.Message;
import com.nba.game.actor.ScoreboardActor;
import com.nba.game.model.Game;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/games")
@RequiredArgsConstructor
public class GameController {
    
    private final ActorSystem actorSystem;
    private final ActorRegistry actorRegistry;
    
    @PostMapping("/create")
    public ResponseEntity<Map<String, String>> createGame(@RequestBody Game game) {
        String actorId = "scoreboard-" + game.getId();
        ScoreboardActor actor = new ScoreboardActor(actorId, game, actorRegistry);
        ActorRef actorRef = actorSystem.createActor(actor);
        actorRegistry.registerLocalActor(actor.getActorPath(), actorRef);
        
        Map<String, String> response = new HashMap<>();
        response.put("actorId", actorId);
        response.put("path", actor.getActorPath());
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/{gameId}/start")
    public ResponseEntity<String> startGame(@PathVariable String gameId) {
        ActorRef actorRef = actorRegistry.resolveActor("/user/ScoreboardActor/scoreboard-" + gameId);
        if (actorRef == null) {
            return ResponseEntity.notFound().build();
        }
        
        Message message = new Message("START_GAME", null, true);
        Object response = actorRef.ask(message, 5000);
        return ResponseEntity.ok(response.toString());
    }
    
    @GetMapping("/{gameId}/score")
    public ResponseEntity<Object> getScore(@PathVariable String gameId) {
        ActorRef actorRef = actorRegistry.resolveActor("/user/ScoreboardActor/scoreboard-" + gameId);
        if (actorRef == null) {
            return ResponseEntity.notFound().build();
        }
        
        Message message = new Message("GET_SCORE", null, true);
        Object response = actorRef.ask(message, 5000);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/{gameId}/action")
    public ResponseEntity<String> recordAction(
            @PathVariable String gameId,
            @RequestBody Map<String, Object> action) {
        
        ActorRef actorRef = actorRegistry.resolveActor("/user/ScoreboardActor/scoreboard-" + gameId);
        if (actorRef == null) {
            return ResponseEntity.notFound().build();
        }
        
        Message message = new Message("PLAYER_ACTION", action, false);
        actorRef.tell(message);
        return ResponseEntity.accepted().body("Action recorded");
    }
}

