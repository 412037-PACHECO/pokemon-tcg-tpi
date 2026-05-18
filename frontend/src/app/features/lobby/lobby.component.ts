import { CommonModule } from '@angular/common';
import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { GameStateView } from '../../core/models/game.model';
import { apiErrorMessage } from '../../core/services/api-error';
import { GameApiService } from '../../core/services/game-api.service';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingStateComponent } from '../../shared/components/loading-state.component';

@Component({
  selector: 'app-lobby',
  imports: [CommonModule, FormsModule, LoadingStateComponent, ErrorStateComponent],
  template: `
    <section class="grid two">
      <div class="panel"><h2>Crear partida</h2><label>Player ID <input [(ngModel)]="playerId" /></label><label>Deck ID <input [(ngModel)]="deckId" /></label><button (click)="create()" [disabled]="loading() || !playerId || !deckId">Crear</button></div>
      <div class="panel"><h2>Unirse</h2><label>Game ID <input [(ngModel)]="gameId" /></label><label>Player ID <input [(ngModel)]="joinPlayerId" /></label><label>Deck ID <input [(ngModel)]="joinDeckId" /></label><button (click)="join()" [disabled]="loading() || !gameId || !joinPlayerId || !joinDeckId">Unirse</button></div>
    </section>
    @if (loading()) { <app-loading-state label="Contactando lobby" /> }
    @if (error()) { <app-error-state [message]="error()!" /> }
    @if (lastGame()) { <section class="panel result"><h2>Partida lista</h2><p><strong>ID:</strong> {{ lastGame()!.gameId }}</p><p><strong>Estado:</strong> {{ lastGame()!.status }}</p><button (click)="goToGame()">Abrir tablero</button></section> }
  `,
  styles: `.panel{display:grid;gap:.8rem}.result{margin-top:1rem}`
})
export class LobbyComponent {
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly lastGame = signal<GameStateView | null>(null);
  playerId = '';
  deckId = '';
  gameId = '';
  joinPlayerId = '';
  joinDeckId = '';

  constructor(private readonly games: GameApiService, private readonly router: Router) {}

  create(): void { this.run(this.games.create(this.playerId, this.deckId), this.playerId); }
  join(): void { this.run(this.games.join(this.gameId, this.joinPlayerId, this.joinDeckId), this.joinPlayerId); }
  goToGame(): void { const game = this.lastGame(); if (game) void this.router.navigate(['/game'], { queryParams: { gameId: game.gameId, playerId: this.playerId || this.joinPlayerId } }); }

  private run(request$: ReturnType<GameApiService['create']>, viewerId: string): void {
    this.loading.set(true); this.error.set(null);
    request$.pipe(finalize(() => this.loading.set(false))).subscribe({ next: game => { this.lastGame.set(game); this.gameId = game.gameId; if (!this.playerId) this.playerId = viewerId; }, error: e => this.error.set(apiErrorMessage(e)) });
  }
}
