package com.tpi.pokemontcg.card;

import com.tpi.pokemontcg.card.model.CardType;
import com.tpi.pokemontcg.card.model.CardSubtype;
import com.tpi.pokemontcg.card.model.CardTemplate;
import com.tpi.pokemontcg.card.model.EnergyCost;
import com.tpi.pokemontcg.card.model.PokemonStage;
import com.tpi.pokemontcg.card.model.PokemonType;
import com.tpi.pokemontcg.card.persistence.CachedCardEntity;
import com.tpi.pokemontcg.card.persistence.CardRepository;
import com.tpi.pokemontcg.card.pokemontcgio.PokemonTcgApiClient;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CardService {
    private final CardRepository repository;
    private final PokemonTcgApiClient apiClient;

    public CardService(CardRepository repository, PokemonTcgApiClient apiClient) {
        this.repository = repository;
        this.apiClient = apiClient;
    }

    public List<CachedCardEntity> search(String name, CardType supertype) {
        if (name != null && !name.isBlank()) return repository.findByNameContainingIgnoreCase(name);
        if (supertype != null) return repository.findBySupertype(supertype);
        return repository.findAll();
    }

    public CachedCardEntity get(String id) { return repository.findById(id).orElseThrow(); }

    public CardTemplate template(String id) { return toTemplate(get(id)); }

    public SyncResult sync(String setCode) {
        List<CachedCardEntity> entities = apiClient.fetchSet(setCode == null ? "xy1" : setCode).stream()
                .map(this::toEntity)
                .toList();
        repository.saveAll(entities);
        int fetched = entities.size();
        return new SyncResult("accepted", fetched);
    }

    public CardTemplate toTemplate(CachedCardEntity entity) {
        var subtypes = parseEnums(entity.getSubtypes(), CardSubtype.class);
        var pokemonTypes = parseEnums(entity.getPokemonTypes(), PokemonType.class);
        PokemonStage stage = subtypes.contains(CardSubtype.STAGE_2) ? PokemonStage.STAGE_2
                : subtypes.contains(CardSubtype.STAGE_1) ? PokemonStage.STAGE_1
                : entity.getSupertype() == CardType.POKEMON ? PokemonStage.BASIC : null;
        return new CardTemplate(entity.getId(), entity.getName(), entity.getSupertype(), subtypes, entity.getHp(), stage, null,
                pokemonTypes, entity.getTrainerType(), entity.getEnergyType(),
                entity.getSupertype() == CardType.POKEMON ? List.of(new com.tpi.pokemontcg.card.model.AttackTemplate("Hit", new EnergyCost(List.of(PokemonType.COLORLESS)), 10, "")) : List.of(),
                List.of(), List.of(), List.of(), entity.getRetreatCost() == null ? 0 : entity.getRetreatCost(), entity.isAceSpec(), entity.isBasicEnergy(), entity.getImageUrl(), entity.getSetCode());
    }

    private CachedCardEntity toEntity(CardTemplate card) {
        var entity = new CachedCardEntity(card.id(), card.name(), card.cardType(), card.subtypes().toString(), card.hp(),
                card.pokemonTypes().toString(), card.aceSpec(), card.basicEnergy(), card.setCode());
        entity.setTrainerType(card.trainerType());
        entity.setEnergyType(card.energyType());
        entity.setImageUrl(card.imageUrl());
        entity.setRetreatCost(card.retreatCost());
        return entity;
    }

    private static <E extends Enum<E>> List<E> parseEnums(String raw, Class<E> type) {
        if (raw == null || raw.isBlank() || raw.equals("[]")) return List.of();
        return java.util.Arrays.stream(raw.replace("[", "").replace("]", "").split(","))
                .map(String::trim).filter(s -> !s.isBlank())
                .map(s -> Enum.valueOf(type, s))
                .toList();
    }

    public record SyncResult(String status, int fetched) {}
}
