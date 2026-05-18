import { Card } from './card.model';

export type SpecialCondition = 'ASLEEP' | 'BURNED' | 'CONFUSED' | 'PARALYZED' | 'POISONED' | string;
export type TurnPhase = 'SETUP' | 'DRAW' | 'MAIN' | 'ATTACK' | 'BETWEEN_TURNS' | string;
export type GameStatus = 'WAITING' | 'SETUP' | 'ACTIVE' | 'FINISHED' | string;

export interface PokemonInPlayView {
  instanceId?: string;
  cardId?: string;
  name?: string;
  maxHp?: number;
  damageCounters?: number;
  attachedEnergies?: string[];
  attachedTool?: string | null;
  specialCondition?: SpecialCondition | null;
  isBurned?: boolean;
  isPoisoned?: boolean;
}

export interface PlayerView {
  playerId: string;
  deckCount?: number;
  deckSize?: number;
  handCount?: number;
  handSize?: number;
  handCardIds?: string[];
  hand?: Card[];
  prizeCount?: number;
  prizeCardsCount?: number;
  activeCardId?: string | null;
  activePokemon?: PokemonInPlayView | null;
  benchCardIds?: string[];
  bench?: PokemonInPlayView[];
  discardCount?: number;
  discardPile?: Card[];
}

export interface TurnFlags {
  energyAttachedThisTurn?: boolean;
  retreatedThisTurn?: boolean;
  supporterPlayedThisTurn?: boolean;
  stadiumPlayedThisTurn?: boolean;
  attackUsedThisTurn?: boolean;
}

export interface GameStateView {
  gameId: string;
  status: GameStatus;
  activePlayerId?: string | null;
  currentTurnPlayerId?: string | null;
  phase?: TurnPhase | null;
  currentPhase?: TurnPhase | null;
  turnNumber?: number;
  self?: PlayerView;
  opponent?: PlayerView;
  myState?: PlayerView;
  opponentState?: PlayerView;
  winnerId?: string | null;
  activeStadium?: Card | null;
  turnFlags?: TurnFlags;
}

export interface GameAction {
  playerId: string;
  actionType: string;
  payload: Record<string, unknown>;
}

export interface GameEvent {
  type: string;
  message?: string;
  [key: string]: unknown;
}

export interface GameLogEntry {
  turnNumber?: number;
  playerId?: string;
  actionType?: string;
  description?: string;
  timestamp?: string;
}
