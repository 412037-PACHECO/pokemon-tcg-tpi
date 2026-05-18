package com.tpi.pokemontcg.game.service;

import java.util.Map;
import java.util.UUID;

public record GameActionRequest(UUID playerId, String actionType, Map<String, Object> payload) {}
