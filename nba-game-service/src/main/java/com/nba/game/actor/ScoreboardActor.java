package com.nba.game.actor;

import com.actorframework.core.actor.AbstractActor;
import com.actorframework.core.actor.ActorRef;
import com.actorframework.core.communication.ActorRegistry;
import com.actorframework.core.message.Message;
import com.nba.game.model.Game;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Acteur représentant le tableau de score d'un match NBA.
 * Met à jour le score, gère le chronomètre et diffuse les mises à jour.
 */
@Slf4j
@Getter
@Setter
public class ScoreboardActor extends AbstractActor {
    
    private Game game;
    private ActorRegistry actorRegistry;
    private ScheduledExecutorService timer;
    private boolean gameRunning = false;
    
    public ScoreboardActor(String actorId) {
        super(actorId);
    }
    
    public ScoreboardActor(String actorId, Game game, ActorRegistry actorRegistry) {
        super(actorId);
        this.game = game;
        this.actorRegistry = actorRegistry;
        this.timer = new ScheduledThreadPoolExecutor(1);
    }
    
    @Override
    protected Object onReceive(Message message) {
        String messageType = message.getMessageType();
        
        switch (messageType) {
            case "START_GAME":
                return startGame();
                
            case "STOP_GAME":
                return stopGame();
                
            case "UPDATE_SCORE":
                return updateScore((Map<String, Object>) message.getPayload());
                
            case "GET_SCORE":
                return getScore();
                
            case "GET_GAME_STATUS":
                return getGameStatus();
                
            case "PLAYER_ACTION":
                return handlePlayerAction((Map<String, Object>) message.getPayload());
                
            case "END_QUARTER":
                return endQuarter();
                
            default:
                log.warn("Unknown message type: {}", messageType);
                return null;
        }
    }
    
    @Override
    public void postStop() {
        super.postStop();
        if (timer != null) {
            timer.shutdown();
        }
    }
    
    private String startGame() {
        if (gameRunning) {
            return "Game already running";
        }
        
        game.setStatus("IN_PROGRESS");
        gameRunning = true;
        
        // Démarrer le chronomètre
        timer.scheduleAtFixedRate(() -> {
            if (gameRunning && game.getTimeRemaining() > 0) {
                game.setTimeRemaining(game.getTimeRemaining() - 1);
                
                // Fin du quart-temps
                if (game.getTimeRemaining() == 0) {
                    endQuarter();
                }
            }
        }, 1, 1, TimeUnit.SECONDS);
        
        log.info("Game {} started", game.getId());
        return "Game started";
    }
    
    private String stopGame() {
        gameRunning = false;
        game.setStatus("FINISHED");
        log.info("Game {} stopped. Final score: {} - {}", 
                 game.getId(), game.getHomeScore(), game.getAwayScore());
        return "Game stopped";
    }
    
    private Map<String, Object> getScore() {
        Map<String, Object> score = new HashMap<>();
        score.put("gameId", game.getId());
        score.put("homeScore", game.getHomeScore());
        score.put("awayScore", game.getAwayScore());
        score.put("quarter", game.getQuarter());
        score.put("timeRemaining", game.getTimeRemaining());
        score.put("status", game.getStatus());
        return score;
    }
    
    private Map<String, Object> getGameStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("game", game);
        status.put("running", gameRunning);
        return status;
    }
    
    private String updateScore(Map<String, Object> update) {
        String team = (String) update.get("team");
        int points = (Integer) update.get("points");
        
        if ("HOME".equals(team)) {
            game.setHomeScore(game.getHomeScore() + points);
        } else if ("AWAY".equals(team)) {
            game.setAwayScore(game.getAwayScore() + points);
        }
        
        log.info("Score updated: {} - {} (Game: {})", 
                 game.getHomeScore(), game.getAwayScore(), game.getId());
        return "Score updated";
    }
    
    private String handlePlayerAction(Map<String, Object> action) {
        String playerId = (String) action.get("playerId");
        String actionType = (String) action.get("action");
        String team = (String) action.get("team");
        
        // Notifier le joueur via le service Player
        ActorRef playerRef = actorRegistry.resolveActor(
            "/nba-player-service/user/PlayerActor/player-" + playerId);
        
        if (playerRef != null) {
            Message playerMessage = new Message("PERFORM_ACTION", actionType, false);
            playerRef.tell(playerMessage);
        }
        
        // Mettre à jour le score si c'est un panier
        if ("SCORE".equals(actionType)) {
            int points = action.containsKey("points") ? (Integer) action.get("points") : 2;
            Map<String, Object> scoreUpdate = new HashMap<>();
            scoreUpdate.put("team", team);
            scoreUpdate.put("points", points);
            updateScore(scoreUpdate);
        }
        
        return "Action processed";
    }
    
    private String endQuarter() {
        game.setQuarter(game.getQuarter() + 1);
        
        if (game.getQuarter() > 4) {
            stopGame();
            return "Game finished";
        } else {
            game.setTimeRemaining(720); // 12 minutes
            log.info("Quarter {} ended. Score: {} - {}", 
                     game.getQuarter() - 1, game.getHomeScore(), game.getAwayScore());
            return "Quarter ended, starting quarter " + game.getQuarter();
        }
    }
}

