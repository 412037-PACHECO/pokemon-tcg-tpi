package com.tpi.pokemontcg.game.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tpi.pokemontcg.card.model.CardTemplate;
import com.tpi.pokemontcg.card.model.CardType;
import com.tpi.pokemontcg.card.model.TrainerType;
import com.tpi.pokemontcg.deck.DeckService;
import com.tpi.pokemontcg.game.engine.TurnManager;
import com.tpi.pokemontcg.game.engine.KnockoutManager;
import com.tpi.pokemontcg.game.engine.RuleValidator;
import com.tpi.pokemontcg.game.engine.StatusEffectManager;
import com.tpi.pokemontcg.game.engine.CoinFlipService;
import com.tpi.pokemontcg.game.engine.DefaultRandomProvider;
import com.tpi.pokemontcg.game.engine.VictoryConditionChecker;
import com.tpi.pokemontcg.game.engine.attack.AttackResolver;
import com.tpi.pokemontcg.game.engine.attack.DamageCalculator;
import com.tpi.pokemontcg.game.model.AttachedCard;
import com.tpi.pokemontcg.game.model.GameState;
import com.tpi.pokemontcg.game.model.GameStatus;
import com.tpi.pokemontcg.game.model.InPlayPokemon;
import com.tpi.pokemontcg.game.model.PlayerGameState;
import com.tpi.pokemontcg.game.model.SpecialCondition;
import com.tpi.pokemontcg.game.model.TurnPhase;
import com.tpi.pokemontcg.game.repository.GameEntity;
import com.tpi.pokemontcg.game.repository.GameLogEntryEntity;
import com.tpi.pokemontcg.game.repository.GameLogEntryRepository;
import com.tpi.pokemontcg.game.repository.GameRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GameService {
    private final GameRepository repository;
    private final GameLogEntryRepository logRepository;
    private final DeckService deckService;
    private final ObjectMapper objectMapper;
    private final GameViewMapper mapper = new GameViewMapper();
    private final TurnManager turnManager = new TurnManager();
    private final RuleValidator validator = new RuleValidator();
    private final AttackResolver attackResolver = new AttackResolver(new DamageCalculator());
    private final StatusEffectManager statusEffectManager = new StatusEffectManager(new CoinFlipService(new DefaultRandomProvider()));
    private final KnockoutManager knockoutManager = new KnockoutManager();
    private final VictoryConditionChecker victoryChecker = new VictoryConditionChecker();

    public GameService(GameRepository repository, GameLogEntryRepository logRepository, DeckService deckService, ObjectMapper objectMapper) {
        this.repository = repository;
        this.logRepository = logRepository;
        this.deckService = deckService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public GameView create(UUID playerId) { return create(playerId, null); }

    @Transactional
    public GameView create(UUID playerId, UUID deckId) {
        GameState state = new GameState(UUID.randomUUID());
        state.players().put(playerId, new PlayerGameState(playerId, deckId == null ? java.util.List.of() : deckService.requirePlayableDeck(playerId, deckId)));
        GameEntity entity = save(state, deckId, null);
        appendLog(entity, state, playerId, "CREATE_GAME", "Player created game", null);
        return mapper.visibleTo(state, playerId);
    }
    @Transactional
    public GameView join(UUID gameId, UUID playerId) { return join(gameId, playerId, null); }

    @Transactional
    public GameView join(UUID gameId, UUID playerId, UUID deckId) {
        GameState state = getState(gameId);
        if (state.player(playerId) != null) throw new IllegalArgumentException("Player already in game");
        if (state.players().size() >= 2) throw new IllegalArgumentException("Game is full");
        state.players().put(playerId, new PlayerGameState(playerId, deckId == null ? java.util.List.of() : deckService.requirePlayableDeck(playerId, deckId)));
        state.setStatus(GameStatus.SETUP);
        state.setActivePlayerId(state.players().keySet().iterator().next());
        GameEntity entity = save(state, null, deckId);
        appendLog(entity, state, playerId, "JOIN_GAME", "Player joined game", null);
        return mapper.visibleTo(state, playerId);
    }
    public GameView view(UUID gameId, UUID viewerId) { return mapper.visibleTo(getState(gameId), viewerId); }
    public GameView.PublicGameView publicView(UUID gameId) {
        GameState state = getState(gameId);
        var players = new ArrayList<>(state.players().values());
        GameView.PlayerView one = players.isEmpty() ? null : mapper.visibleTo(state, players.get(0).playerId()).self().withoutPrivateCards();
        GameView.PlayerView two = players.size() < 2 ? null : mapper.visibleTo(state, players.get(1).playerId()).self().withoutPrivateCards();
        return new GameView.PublicGameView(state.id(), state.status(), state.activePlayerId(), state.phase(), toPublic(one), toPublic(two), state.winnerId());
    }

    @Transactional
    public GameView action(UUID gameId, GameActionRequest request) {
        GameState state = getState(gameId);
        requireActivePlayer(state, request.playerId());
        switch (request.actionType()) {
            case "SETUP_CHOOSE_ACTIVE" -> chooseSetupActive(state, request.playerId(), intPayload(request, "handCardIndex"));
            case "SETUP_CHOOSE_BENCH" -> chooseSetupBench(state, request.playerId(), request.payload().get("handCardIndices"));
            case "PLACE_ON_BENCH" -> placeOnBench(state, request.playerId(), intPayload(request, "handCardIndex"));
            case "ATTACH_ENERGY" -> attachEnergy(state, request.playerId(), intPayload(request, "handCardIndex"), targetIndex(request));
            case "EVOLVE" -> evolve(state, request.playerId(), intPayload(request, "handCardIndex"), targetIndex(request));
            case "PLAY_TRAINER" -> playTrainer(state, request.playerId(), intPayload(request, "handCardIndex"));
            case "RETREAT" -> retreat(state, request.playerId(), intPayload(request, "newActiveBenchIndex"));
            case "ATTACK" -> attack(state, request.playerId(), intPayload(request, "attackIndex"));
            case "END_TURN", "END_PHASE" -> completeTurn(state, "Player ended turn");
            default -> throw new IllegalArgumentException("Unsupported action: " + request.actionType());
        }
        GameEntity entity = save(state, null, null);
        appendLog(entity, state, request.playerId(), request.actionType(), "Player performed " + request.actionType(), payloadJson(request));
        if ("ATTACK".equals(request.actionType())) {
            appendLog(entity, state, request.playerId(), "ATTACK_RESOLVED", "Attack damage, knockout and prize checks resolved", null);
        }
        if (state.status() == GameStatus.FINISHED) {
            appendLog(entity, state, state.winnerId(), "VICTORY", "Game finished with winner", null);
        }
        return mapper.visibleTo(state, request.playerId());
    }
    public GameState getState(UUID gameId) { return fromEntity(repository.findById(gameId).orElseThrow(() -> new IllegalArgumentException("Game not found"))); }

    public List<UUID> participantIds(UUID gameId) {
        return getState(gameId).players().keySet().stream().toList();
    }

    public Map<String, Object> log(UUID gameId) {
        repository.findById(gameId).orElseThrow(() -> new IllegalArgumentException("Game not found"));
        return Map.of(
                "gameId", gameId,
                "entries", logRepository.findByGame_IdOrderBySequenceNumberAsc(gameId).stream().map(e -> Map.of(
                        "turnNumber", e.getTurnNumber(),
                        "sequenceNumber", e.getSequenceNumber(),
                        "playerId", e.getPlayerId(),
                        "actionType", e.getActionType(),
                        "description", e.getDescription(),
                        "timestamp", e.getCreatedAt()))
                        .toList());
    }

    private GameEntity save(GameState state, UUID player1DeckId, UUID player2DeckId) {
        GameEntity entity = repository.findById(state.id()).orElseGet(() -> new GameEntity(state.id(), firstPlayerId(state), player1DeckId, state.status(), state.phase(), "{}"));
        var ids = new ArrayList<>(state.players().keySet());
        if (!ids.isEmpty()) entity.setCurrentTurnPlayerId(state.activePlayerId());
        if (ids.size() > 1) entity.setPlayer2Id(ids.get(1));
        if (player1DeckId != null) entity.setPlayer1DeckId(player1DeckId);
        if (player2DeckId != null) entity.setPlayer2DeckId(player2DeckId);
        entity.setStatus(state.status());
        entity.setCurrentPhase(state.phase());
        entity.setWinnerId(state.winnerId());
        entity.setGameStateJson(toJson(state));
        entity.touch();
        return repository.save(entity);
    }

    private void appendLog(GameEntity entity, GameState state, UUID playerId, String actionType, String description, String payloadJson) {
        long nextSequence = logRepository.countByGame_Id(state.id()) + 1;
        logRepository.save(new GameLogEntryEntity(entity, Math.max(1, entity.getTurnNumber()), nextSequence, playerId, actionType, description, payloadJson));
    }

    private String payloadJson(GameActionRequest request) {
        try { return objectMapper.writeValueAsString(request.payload()); }
        catch (JsonProcessingException e) { return "{}"; }
    }

    private UUID firstPlayerId(GameState state) { return state.players().keySet().stream().findFirst().orElseThrow(); }

    private String toJson(GameState state) {
        try {
            return objectMapper.writeValueAsString(GameStateDocument.from(state));
        } catch (JsonProcessingException e) { throw new IllegalStateException("Could not serialize game state", e); }
    }

    private GameState fromEntity(GameEntity entity) {
        GameStateDocument snapshot;
        try { snapshot = objectMapper.readValue(entity.getGameStateJson(), GameStateDocument.class); }
        catch (Exception e) { snapshot = GameStateDocument.empty(entity); }
        GameState state = new GameState(entity.getId());
        state.setStatus(snapshot.status == null ? entity.getStatus() : snapshot.status);
        state.setActivePlayerId(snapshot.activePlayerId == null ? entity.getCurrentTurnPlayerId() : snapshot.activePlayerId);
        state.setPhase(snapshot.phase == null ? entity.getCurrentPhase() : snapshot.phase);
        state.setWinnerId(snapshot.winnerId == null ? entity.getWinnerId() : snapshot.winnerId);
        if (snapshot.turnFlags != null) copyFlags(snapshot.turnFlags, state.turnFlags());
        if (snapshot.stadium != null) state.setStadium(snapshot.stadium);
        snapshot.players.stream().filter(java.util.Objects::nonNull).forEach(p -> state.players().put(p.playerId, p.toDomain()));
        return state;
    }

    private static void copyFlags(TurnFlagsDocument source, com.tpi.pokemontcg.game.model.TurnFlags target) {
        target.energyAttachedThisTurn = source.energyAttachedThisTurn;
        target.retreatedThisTurn = source.retreatedThisTurn;
        target.supporterPlayedThisTurn = source.supporterPlayedThisTurn;
        target.stadiumPlayedThisTurn = source.stadiumPlayedThisTurn;
        target.attackUsedThisTurn = source.attackUsedThisTurn;
        target.firstTurnOfGame = source.firstTurnOfGame;
    }

    private static class GameStateDocument {
        public GameStatus status;
        public UUID activePlayerId;
        public TurnPhase phase;
        public UUID winnerId;
        public CardTemplate stadium;
        public TurnFlagsDocument turnFlags;
        public java.util.List<PlayerStateDocument> players = java.util.List.of();

        static GameStateDocument from(GameState state) {
            var doc = new GameStateDocument();
            doc.status = state.status();
            doc.activePlayerId = state.activePlayerId();
            doc.phase = state.phase();
            doc.winnerId = state.winnerId();
            doc.stadium = state.stadium();
            doc.turnFlags = TurnFlagsDocument.from(state.turnFlags());
            doc.players = state.players().values().stream().map(PlayerStateDocument::from).toList();
            return doc;
        }

        static GameStateDocument empty(GameEntity entity) {
            var doc = new GameStateDocument();
            doc.status = entity.getStatus();
            doc.activePlayerId = entity.getCurrentTurnPlayerId();
            doc.phase = entity.getCurrentPhase();
            doc.winnerId = entity.getWinnerId();
            doc.players = java.util.stream.Stream.of(entity.getPlayer1Id(), entity.getPlayer2Id())
                    .filter(java.util.Objects::nonNull)
                    .map(id -> { var p = new PlayerStateDocument(); p.playerId = id; return p; })
                    .toList();
            return doc;
        }
    }

    private static class TurnFlagsDocument {
        public boolean energyAttachedThisTurn;
        public boolean retreatedThisTurn;
        public boolean supporterPlayedThisTurn;
        public boolean stadiumPlayedThisTurn;
        public boolean attackUsedThisTurn;
        public boolean firstTurnOfGame;
        static TurnFlagsDocument from(com.tpi.pokemontcg.game.model.TurnFlags flags) {
            var doc = new TurnFlagsDocument();
            doc.energyAttachedThisTurn = flags.energyAttachedThisTurn;
            doc.retreatedThisTurn = flags.retreatedThisTurn;
            doc.supporterPlayedThisTurn = flags.supporterPlayedThisTurn;
            doc.stadiumPlayedThisTurn = flags.stadiumPlayedThisTurn;
            doc.attackUsedThisTurn = flags.attackUsedThisTurn;
            doc.firstTurnOfGame = flags.firstTurnOfGame;
            return doc;
        }
    }

    private static class PlayerStateDocument {
        public UUID playerId;
        public java.util.List<CardTemplate> deck = java.util.List.of();
        public java.util.List<CardTemplate> hand = java.util.List.of();
        public java.util.List<CardTemplate> prizes = java.util.List.of();
        public java.util.List<CardTemplate> discard = java.util.List.of();
        public java.util.List<InPlayPokemonDocument> bench = java.util.List.of();
        public InPlayPokemonDocument active;
        public int mulligans;

        static PlayerStateDocument from(PlayerGameState player) {
            var doc = new PlayerStateDocument();
            doc.playerId = player.playerId();
            doc.deck = java.util.List.copyOf(player.deck());
            doc.hand = java.util.List.copyOf(player.hand());
            doc.prizes = java.util.List.copyOf(player.prizes());
            doc.discard = java.util.List.copyOf(player.discard());
            doc.bench = player.bench().stream().map(InPlayPokemonDocument::from).toList();
            doc.active = player.active() == null ? null : InPlayPokemonDocument.from(player.active());
            doc.mulligans = player.mulligans();
            return doc;
        }

        PlayerGameState toDomain() {
            var player = new PlayerGameState(playerId, deck == null ? java.util.List.of() : deck);
            if (hand != null) player.hand().addAll(hand);
            if (prizes != null) player.prizes().addAll(prizes);
            if (discard != null) player.discard().addAll(discard);
            if (bench != null) bench.forEach(p -> player.bench().add(p.toDomain()));
            if (active != null) player.setActive(active.toDomain());
            for (int i = 0; i < mulligans; i++) player.incrementMulligans();
            return player;
        }
    }

    private static class InPlayPokemonDocument {
        public CardTemplate template;
        public java.util.List<CardTemplate> evolutionStack = java.util.List.of();
        public java.util.List<AttachedCard> attachedCards = java.util.List.of();
        public java.util.Set<com.tpi.pokemontcg.game.model.SpecialCondition> conditions = java.util.Set.of();
        public int damageCounters;
        public boolean enteredThisTurn;
        public boolean evolvedThisTurn;

        static InPlayPokemonDocument from(InPlayPokemon pokemon) {
            var doc = new InPlayPokemonDocument();
            doc.template = pokemon.template();
            doc.evolutionStack = java.util.List.copyOf(pokemon.evolutionStack());
            doc.attachedCards = java.util.List.copyOf(pokemon.attachedCards());
            doc.conditions = java.util.Set.copyOf(pokemon.conditions());
            doc.damageCounters = pokemon.damageCounters();
            doc.enteredThisTurn = pokemon.enteredThisTurn();
            doc.evolvedThisTurn = pokemon.evolvedThisTurn();
            return doc;
        }

        InPlayPokemon toDomain() {
            CardTemplate base = evolutionStack == null || evolutionStack.isEmpty() ? template : evolutionStack.getFirst();
            var pokemon = new InPlayPokemon(base);
            if (evolutionStack != null) evolutionStack.stream().skip(1).forEach(pokemon::evolve);
            if (template != null && !pokemon.template().id().equals(template.id())) pokemon.evolve(template);
            if (attachedCards != null) pokemon.attachedCards().addAll(attachedCards);
            if (conditions != null) pokemon.conditions().addAll(conditions);
            pokemon.restoreDamageCounters(damageCounters);
            pokemon.restoreEnteredThisTurn(enteredThisTurn);
            pokemon.restoreEvolvedThisTurn(evolvedThisTurn);
            return pokemon;
        }
    }

    private static GameView.PublicPlayerView toPublic(GameView.PlayerView view) {
        return view == null ? null : new GameView.PublicPlayerView(view.playerId(), view.deckCount(), view.handCount(), view.prizeCount(), view.activeCardId(), view.benchCardIds(), view.discardCount());
    }

    private void requireActivePlayer(GameState state, UUID playerId) {
        if (state.player(playerId) == null) throw new IllegalArgumentException("Player is not in game");
        if (state.activePlayerId() != null && state.status() == GameStatus.ACTIVE && !state.activePlayerId().equals(playerId)) throw new IllegalArgumentException("Not current player");
    }

    private void chooseSetupActive(GameState state, UUID playerId, int handIndex) {
        PlayerGameState p = state.player(playerId);
        CardTemplate card = removeFromHand(p, handIndex);
        if (!card.isBasicPokemon()) throw new IllegalArgumentException("Active must be Basic Pokemon");
        p.setActive(new InPlayPokemon(card));
    }
    private void chooseSetupBench(GameState state, UUID playerId, Object rawIndices) {
        if (!(rawIndices instanceof java.util.List<?> indices)) throw new IllegalArgumentException("handCardIndices required");
        indices.stream().mapToInt(v -> ((Number) v).intValue()).boxed().sorted(java.util.Comparator.reverseOrder())
                .forEach(i -> placeSetupBench(state.player(playerId), i));
    }
    private void placeSetupBench(PlayerGameState p, int handIndex) {
        if (p.bench().size() >= 5) throw new IllegalArgumentException("Bench is full");
        CardTemplate card = removeFromHand(p, handIndex);
        if (!card.isBasicPokemon()) throw new IllegalArgumentException("Bench card must be Basic Pokemon");
        p.bench().add(new InPlayPokemon(card));
    }
    private void placeOnBench(GameState state, UUID playerId, int handIndex) { CardTemplate card = state.player(playerId).hand().get(handIndex); failIfInvalid(validator.canPlaceOnBench(state, playerId, card)); state.player(playerId).bench().add(new InPlayPokemon(removeFromHand(state.player(playerId), handIndex))); }
    private void attachEnergy(GameState state, UUID playerId, int handIndex, int targetIndex) { CardTemplate card = state.player(playerId).hand().get(handIndex); failIfInvalid(validator.canAttachEnergy(state, playerId, card)); target(state.player(playerId), targetIndex).attachedCards().add(new AttachedCard(removeFromHand(state.player(playerId), handIndex), card.pokemonTypes().isEmpty() ? com.tpi.pokemontcg.card.model.PokemonType.COLORLESS : card.pokemonTypes().getFirst())); state.turnFlags().energyAttachedThisTurn = true; }
    private void evolve(GameState state, UUID playerId, int handIndex, int targetIndex) { InPlayPokemon target = target(state.player(playerId), targetIndex); CardTemplate card = state.player(playerId).hand().get(handIndex); failIfInvalid(validator.canEvolve(state, playerId, target, card)); target.evolve(removeFromHand(state.player(playerId), handIndex)); }
    private void playTrainer(GameState state, UUID playerId, int handIndex) { CardTemplate card = state.player(playerId).hand().get(handIndex); failIfInvalid(validator.canPlayTrainer(state, card)); if (card.trainerType() == TrainerType.SUPPORTER) state.turnFlags().supporterPlayedThisTurn = true; if (card.trainerType() == TrainerType.STADIUM) { state.turnFlags().stadiumPlayedThisTurn = true; if (state.stadium() != null) state.player(playerId).discard().add(state.stadium()); state.setStadium(card); } state.player(playerId).discard().add(removeFromHand(state.player(playerId), handIndex)); }
    private void retreat(GameState state, UUID playerId, int newActiveBenchIndex) { PlayerGameState p = state.player(playerId); failIfInvalid(validator.canRetreat(state, playerId)); InPlayPokemon old = p.active(); if (old.attachedCards().size() < old.template().retreatCost()) throw new IllegalArgumentException("Not enough energy to retreat"); for (int i = 0; i < old.template().retreatCost(); i++) p.discard().add(old.attachedCards().remove(0).card()); InPlayPokemon next = p.bench().remove(newActiveBenchIndex); statusEffectManager.clearConditionsOnRetreat(old); p.bench().add(old); p.setActive(next); state.turnFlags().retreatedThisTurn = true; }
    private void attack(GameState state, UUID playerId, int attackIndex) {
        failIfInvalid(validator.canAttack(state, playerId, attackIndex));
        InPlayPokemon attacker = state.player(playerId).active();
        if (attacker.conditions().contains(SpecialCondition.ASLEEP) || attacker.conditions().contains(SpecialCondition.PARALYZED)) throw new IllegalArgumentException("Cannot attack while Asleep or Paralyzed");
        if (attacker.conditions().contains(SpecialCondition.CONFUSED) && !statusEffectManager.resolveConfusion(attacker)) {
            resolveKnockoutsAndVictory(state);
            state.turnFlags().attackUsedThisTurn = true;
            completeTurn(state, "Confused attack failed");
            return;
        }
        failIfInvalid(attackResolver.resolve(attacker, state.opponent(playerId).active(), attackIndex));
        resolveKnockoutsAndVictory(state);
        state.turnFlags().attackUsedThisTurn = true;
        completeTurn(state, "Attack ended turn");
    }

    private void completeTurn(GameState state, String reason) {
        if (state.status() == GameStatus.FINISHED) return;
        if (state.phase() == TurnPhase.DRAW) turnManager.advance(state);
        if (state.phase() == TurnPhase.MAIN) state.setPhase(TurnPhase.BETWEEN_TURNS);
        if (state.phase() == TurnPhase.ATTACK) state.setPhase(TurnPhase.BETWEEN_TURNS);
        processBetweenTurns(state);
        resolveKnockoutsAndVictory(state);
        if (state.status() != GameStatus.FINISHED) turnManager.advance(state);
    }

    private void processBetweenTurns(GameState state) { state.players().values().forEach(statusEffectManager::processBetweenTurns); }

    private void resolveKnockoutsAndVictory(GameState state) {
        if (state.players().size() < 2) return;
        var players = new ArrayList<>(state.players().values());
        knockoutManager.resolveActiveKnockout(players.get(0), players.get(1));
        knockoutManager.resolveActiveKnockout(players.get(1), players.get(0));
        var victory = victoryChecker.check(state);
        if (victory.gameOver()) { state.setWinnerId(victory.winnerId()); state.setStatus(GameStatus.FINISHED); }
    }
    private static void failIfInvalid(com.tpi.pokemontcg.game.engine.ValidationResult result) { if (!result.valid()) throw new IllegalArgumentException(result.reason()); }
    private static CardTemplate removeFromHand(PlayerGameState p, int index) { return p.hand().remove(index); }
    private static InPlayPokemon target(PlayerGameState p, int index) { return index < 0 ? p.active() : p.bench().get(index); }
    private static int intPayload(GameActionRequest request, String key) { return ((Number) request.payload().get(key)).intValue(); }
    private static int targetIndex(GameActionRequest request) { Object value = request.payload().getOrDefault("targetPokemonIndex", request.payload().get("targetBenchIndex")); return value == null ? -1 : ((Number) value).intValue(); }
}
