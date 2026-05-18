import { Card } from './card.model';

export interface DeckCard {
  card?: Card;
  cardId?: string;
  quantity: number;
}

export interface Deck {
  id: string;
  playerId?: string;
  name: string;
  cards: DeckCard[];
  cardCount?: number;
  isValid?: boolean;
  valid?: boolean;
  validationErrors?: string[];
}

export interface DeckValidationResult {
  valid?: boolean;
  isValid?: boolean;
  errors: string[];
}

export interface CreateDeckRequest {
  name: string;
  cards: Array<{ cardId: string; quantity: number }>;
}
