package com.tpi.pokemontcg.card.persistence;

import com.tpi.pokemontcg.card.model.CardType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardRepository extends JpaRepository<CachedCardEntity, String> {
    List<CachedCardEntity> findByNameContainingIgnoreCase(String name);
    List<CachedCardEntity> findBySupertype(CardType supertype);
}
