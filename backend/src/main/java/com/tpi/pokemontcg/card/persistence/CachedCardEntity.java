package com.tpi.pokemontcg.card.persistence;

import com.tpi.pokemontcg.card.model.CardType;
import com.tpi.pokemontcg.card.model.EnergyType;
import com.tpi.pokemontcg.card.model.TrainerType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cached_cards")
public class CachedCardEntity {
    @Id
    private String id;
    private String name;
    @Enumerated(EnumType.STRING)
    private CardType supertype;
    @Column(columnDefinition = "TEXT")
    private String subtypes;
    private Integer hp;
    @Column(name = "pokemon_types", columnDefinition = "TEXT")
    private String pokemonTypes;
    @Enumerated(EnumType.STRING)
    private TrainerType trainerType;
    @Enumerated(EnumType.STRING)
    private EnergyType energyType;
    @Column(columnDefinition = "TEXT")
    private String imageUrl;
    @Column(columnDefinition = "TEXT")
    private String attacksJson;
    @Column(columnDefinition = "TEXT")
    private String weaknessesJson;
    @Column(columnDefinition = "TEXT")
    private String resistancesJson;
    private Integer retreatCost;
    private boolean aceSpec;
    private boolean basicEnergy;
    private String setCode;

    public CachedCardEntity() {}

    public CachedCardEntity(String id, String name, CardType supertype, String subtypes, Integer hp,
            String pokemonTypes, boolean aceSpec, boolean basicEnergy, String setCode) {
        this.id = id; this.name = name; this.supertype = supertype; this.subtypes = subtypes; this.hp = hp;
        this.pokemonTypes = pokemonTypes; this.aceSpec = aceSpec; this.basicEnergy = basicEnergy; this.setCode = setCode;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public CardType getSupertype() { return supertype; }
    public String getSubtypes() { return subtypes; }
    public Integer getHp() { return hp; }
    public String getPokemonTypes() { return pokemonTypes; }
    public TrainerType getTrainerType() { return trainerType; }
    public EnergyType getEnergyType() { return energyType; }
    public String getImageUrl() { return imageUrl; }
    public String getAttacksJson() { return attacksJson; }
    public String getWeaknessesJson() { return weaknessesJson; }
    public String getResistancesJson() { return resistancesJson; }
    public Integer getRetreatCost() { return retreatCost; }
    public boolean isAceSpec() { return aceSpec; }
    public boolean isBasicEnergy() { return basicEnergy; }
    public String getSetCode() { return setCode; }
    public void setTrainerType(TrainerType trainerType) { this.trainerType = trainerType; }
    public void setEnergyType(EnergyType energyType) { this.energyType = energyType; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setAttacksJson(String attacksJson) { this.attacksJson = attacksJson; }
    public void setWeaknessesJson(String weaknessesJson) { this.weaknessesJson = weaknessesJson; }
    public void setResistancesJson(String resistancesJson) { this.resistancesJson = resistancesJson; }
    public void setRetreatCost(Integer retreatCost) { this.retreatCost = retreatCost; }
}
