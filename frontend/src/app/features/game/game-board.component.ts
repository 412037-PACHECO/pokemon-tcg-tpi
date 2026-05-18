import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { finalize, Subscription } from 'rxjs';
import { GameAction, GameLogEntry, GameStateView, PlayerView } from '../../core/models/game.model';
import { apiErrorMessage } from '../../core/services/api-error';
import { GameApiService } from '../../core/services/game-api.service';
import { GameWebSocketService } from '../../core/services/game-websocket.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingStateComponent } from '../../shared/components/loading-state.component';

@Component({
  selector: 'app-game-board',
  imports: [CommonModule, FormsModule, LoadingStateComponent, ErrorStateComponent, EmptyStateComponent],
  template: `
    <section class="panel toolbar"><label>Game ID <input [(ngModel)]="gameId" /></label><label>Viewer/Player ID <input [(ngModel)]="playerId" /></label><button (click)="load()" [disabled]="loading() || !gameId || !playerId">Cargar estado</button><span class="badge">WS: {{ wsStatus() }}</span></section>
    @if (loading()) { <app-loading-state label="Actualizando tablero desde backend" /> }
    @if (error()) { <app-error-state [message]="error()!" /> }
    @if (!state()) { <app-empty-state title="Sin partida cargada" detail="Ingresá gameId y playerId para consultar el estado confirmado por servidor." /> }
    @if (state(); as game) {
      <section class="board">
        <div class="table-header panel"><span class="badge">{{ game.status }}</span><span>Fase: <b>{{ phase(game) }}</b></span><span>Turno: <b>{{ game.activePlayerId ?? game.currentTurnPlayerId ?? '—' }}</b></span>@if (game.winnerId) { <span class="success">Ganador: {{ game.winnerId }}</span> }</div>
        <div class="zone opponent"><h2>Rival</h2><ng-container *ngTemplateOutlet="playerTpl; context: { $implicit: opponent(game), hidden: true }" /></div>
        <div class="zone self"><h2>Vos</h2><ng-container *ngTemplateOutlet="playerTpl; context: { $implicit: self(game), hidden: false }" /></div>
      </section>

      <ng-template #playerTpl let-player let-hidden="hidden">
        @if (player) {
          <div class="player-grid"><div class="pokemon active"><strong>Activo</strong><p>{{ activeName(player) }}</p></div><div class="bench"><strong>Banca</strong><div class="bench-list">@for (id of benchIds(player); track $index) { <span>{{ id }}</span> } @empty { <span class="muted">Vacía</span> }</div></div><div class="counts"><span>Mazo: {{ player.deckCount ?? player.deckSize ?? 0 }}</span><span>Mano: {{ player.handCount ?? player.handSize ?? player.hand?.length ?? 0 }}</span><span>Premios: {{ player.prizeCount ?? player.prizeCardsCount ?? 0 }}</span><span>Descarte: {{ player.discardCount ?? player.discardPile?.length ?? 0 }}</span></div></div>
          @if (!hidden) { <div class="hand"><strong>Mano propia</strong><div>@for (cardId of player.handCardIds ?? []; track $index) { <span class="hand-card">{{ cardId }}</span> } @for (card of player.hand ?? []; track card.id) { <span class="hand-card">{{ card.name }}</span> } @if ((player.handCardIds?.length ?? 0) === 0 && (player.hand?.length ?? 0) === 0) { <span class="muted">El backend no envió cartas de mano.</span> }</div></div> }
          @else { <p class="muted">Contenido de mano rival oculto: solo se muestra el contador enviado por backend.</p> }
        }
      </ng-template>

      <section class="grid two">
        <div class="panel"><h2>Enviar intención</h2><p class="muted">No hay update optimista: se actualiza solo con la respuesta del backend.</p><div class="grid"><label>Acción <select [(ngModel)]="actionType"><option>SETUP_CHOOSE_ACTIVE</option><option>SETUP_CHOOSE_BENCH</option><option>PLACE_ON_BENCH</option><option>ATTACH_ENERGY</option><option>EVOLVE</option><option>PLAY_TRAINER</option><option>RETREAT</option><option>ATTACK</option><option>END_TURN</option></select></label><label>Payload JSON <textarea [(ngModel)]="payloadText" rows="5"></textarea></label><button (click)="sendAction()" [disabled]="loading() || !playerId">Enviar al backend</button></div></div>
        <div class="panel log"><h2>Log</h2><button (click)="loadLog()" [disabled]="!gameId">Recargar log</button>@for (entry of log(); track $index) { <p><span class="badge">{{ entry.actionType ?? 'EVENT' }}</span> {{ entry.description ?? (entry | json) }}</p> } @empty { <p class="muted">Sin entradas cargadas.</p> }</div>
      </section>
    }
  `,
  styles: `.board{display:grid;gap:1rem;margin:1rem 0}.table-header{display:flex;gap:1rem;flex-wrap:wrap;align-items:center}.zone{border-radius:28px;padding:1rem;border:1px solid var(--line);background:linear-gradient(135deg,#eff6ff,#fff)}.opponent{background:linear-gradient(135deg,#fee2e2,#fff)}.player-grid{display:grid;grid-template-columns:220px 1fr 190px;gap:1rem}.pokemon,.bench,.counts,.hand{background:white;border:1px solid var(--line);border-radius:18px;padding:1rem}.counts{display:grid;gap:.35rem}.bench-list,.hand div{display:flex;gap:.5rem;flex-wrap:wrap}.bench-list span,.hand-card{background:#e0f2fe;border-radius:999px;padding:.3rem .6rem;font-weight:800}.log p{border-bottom:1px solid var(--line);padding-bottom:.5rem}@media(max-width:900px){.player-grid{grid-template-columns:1fr}}`
})
export class GameBoardComponent implements OnInit, OnDestroy {
  readonly state = signal<GameStateView | null>(null);
  readonly log = signal<GameLogEntry[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly wsStatus = signal('disconnected');
  gameId = '';
  playerId = '';
  actionType = 'END_TURN';
  payloadText = '{}';
  private readonly sub = new Subscription();

  constructor(private readonly games: GameApiService, private readonly ws: GameWebSocketService, route: ActivatedRoute) {
    this.gameId = route.snapshot.queryParamMap.get('gameId') ?? '';
    this.playerId = route.snapshot.queryParamMap.get('playerId') ?? '';
  }

  ngOnInit(): void {
    this.sub.add(this.ws.connectionState$.subscribe(s => this.wsStatus.set(s)));
    this.sub.add(this.ws.state$.subscribe(s => this.state.set(s)));
    if (this.gameId && this.playerId) this.load();
  }
  ngOnDestroy(): void { this.sub.unsubscribe(); this.ws.disconnect(); }

  load(): void {
    this.loading.set(true); this.error.set(null);
    this.ws.connect(this.gameId, this.playerId);
    this.games.state(this.gameId, this.playerId).pipe(finalize(() => this.loading.set(false))).subscribe({ next: s => { this.state.set(s); this.loadLog(); }, error: e => this.error.set(apiErrorMessage(e)) });
  }

  sendAction(): void {
    let payload: Record<string, unknown>;
    try { payload = JSON.parse(this.payloadText) as Record<string, unknown>; } catch { this.error.set('Payload JSON inválido.'); return; }
    const action: GameAction = { playerId: this.playerId, actionType: this.actionType, payload };
    this.loading.set(true); this.error.set(null);
    this.games.action(this.gameId, action).pipe(finalize(() => this.loading.set(false))).subscribe({ next: s => { this.state.set(s); this.loadLog(); }, error: e => this.error.set(apiErrorMessage(e)) });
  }

  loadLog(): void { if (!this.gameId) return; this.games.log(this.gameId).subscribe({ next: r => this.log.set(r.entries ?? []), error: () => this.log.set([]) }); }
  self(game: GameStateView): PlayerView | undefined { return game.self ?? game.myState; }
  opponent(game: GameStateView): PlayerView | undefined { return game.opponent ?? game.opponentState; }
  phase(game: GameStateView): string { return game.phase ?? game.currentPhase ?? '—'; }
  activeName(player: PlayerView): string { return player.activePokemon?.name ?? player.activePokemon?.cardId ?? player.activeCardId ?? 'Sin activo'; }
  benchIds(player: PlayerView): string[] { return player.bench?.map(p => p.name ?? p.cardId ?? 'Pokémon') ?? player.benchCardIds ?? []; }
}
