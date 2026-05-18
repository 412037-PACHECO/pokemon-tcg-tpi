export type CardType = 'POKEMON' | 'TRAINER' | 'ENERGY';
export type PokemonStage = 'BASIC' | 'STAGE_1' | 'STAGE_2' | string;

export interface Attack {
  name: string;
  cost?: string[];
  baseDamage?: number | string | null;
  damage?: number | string | null;
  effectText?: string | null;
  text?: string | null;
}

export interface Ability {
  name: string;
  text?: string | null;
}

export interface WeaknessResistance {
  type: string;
  value: string;
}

export interface Card {
  id: string;
  name: string;
  cardType?: CardType;
  supertype?: CardType;
  subtypes?: string[];
  hp?: number | null;
  stage?: PokemonStage | null;
  evolvesFrom?: string | null;
  pokemonTypes?: string[];
  types?: string[];
  trainerType?: string | null;
  energyType?: string | null;
  attacks?: Attack[];
  abilities?: Ability[];
  weaknesses?: WeaknessResistance[];
  resistances?: WeaknessResistance[];
  retreatCost?: number;
  aceSpec?: boolean;
  isAceSp?: boolean;
  basicEnergy?: boolean;
  imageUrl?: string | null;
  setCode?: string;
}

export interface CardsResponse {
  cards: Card[];
  totalCount: number;
  page: number;
  size: number;
}
