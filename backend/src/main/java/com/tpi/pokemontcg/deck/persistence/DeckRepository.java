package com.tpi.pokemontcg.deck.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeckRepository extends JpaRepository<DeckEntity, UUID> {
    List<DeckEntity> findByPlayerId(UUID playerId);
}
