package com.tpi.pokemontcg.game.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameLogEntryRepository extends JpaRepository<GameLogEntryEntity, Long> {
    List<GameLogEntryEntity> findByGame_IdOrderBySequenceNumberAsc(UUID gameId);
    long countByGame_Id(UUID gameId);
}
