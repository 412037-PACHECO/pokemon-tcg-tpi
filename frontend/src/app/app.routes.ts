import { Routes } from '@angular/router';
import { CardsComponent } from './features/cards/cards.component';
import { DeckBuilderComponent } from './features/decks/deck-builder.component';
import { GameBoardComponent } from './features/game/game-board.component';
import { LobbyComponent } from './features/lobby/lobby.component';

export const routes: Routes = [
  { path: 'cards', component: CardsComponent },
  { path: 'decks', component: DeckBuilderComponent },
  { path: 'lobby', component: LobbyComponent },
  { path: 'game', component: GameBoardComponent },
  { path: '', pathMatch: 'full', redirectTo: 'cards' },
  { path: '**', redirectTo: 'cards' }
];
