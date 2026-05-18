import { CommonModule } from '@angular/common';
import { Component, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { Card, CardType } from '../../core/models/card.model';
import { apiErrorMessage } from '../../core/services/api-error';
import { CardApiService } from '../../core/services/card-api.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingStateComponent } from '../../shared/components/loading-state.component';

@Component({
  selector: 'app-cards',
  imports: [CommonModule, FormsModule, LoadingStateComponent, ErrorStateComponent, EmptyStateComponent],
  template: `
    <section class="panel">
      <div class="toolbar">
        <label>Buscar por nombre <input [(ngModel)]="search" (keyup.enter)="load()" placeholder="Froakie, Venusaur..." /></label>
        <label>Tipo <select [(ngModel)]="supertype" (change)="load()"><option value="">Todos</option><option value="POKEMON">Pokémon</option><option value="TRAINER">Trainer</option><option value="ENERGY">Energy</option></select></label>
        <button (click)="load()" [disabled]="loading()">Buscar</button>
        <button class="secondary" (click)="sync()" [disabled]="loading() || syncing()">Sincronizar cache</button>
      </div>
      <p class="muted">La pantalla lee el caché local del backend. No llama directo a pokemontcg.io.</p>
    </section>

    @if (loading()) { <app-loading-state label="Cargando cartas desde backend" /> }
    @if (error()) { <app-error-state [message]="error()!" /> }
    @if (!loading() && cards().length === 0 && !error()) { <app-empty-state title="No hay cartas" detail="Sincronizá el caché o ajustá los filtros." /> }

    <section class="cards-grid">
      @for (card of cards(); track card.id) {
        <article class="card-tile">
          @if (card.imageUrl) { <img [src]="card.imageUrl" [alt]="card.name" /> }
          @else { <div class="placeholder">{{ card.name.slice(0, 2) }}</div> }
          <div class="card-body">
            <div class="row"><h3>{{ card.name }}</h3><span class="badge">{{ typeOf(card) }}</span></div>
            <p class="muted">HP {{ card.hp ?? '—' }} · {{ stageOf(card) }} · {{ typesOf(card).join(', ') || 'Sin tipo' }}</p>
            @if ((card.attacks?.length ?? 0) > 0) {
              <div class="attacks">
                @for (attack of card.attacks; track attack.name) {
                  <p><strong>{{ attack.name }}</strong> <span>{{ attack.baseDamage ?? attack.damage ?? '' }}</span><br /><small>{{ attack.effectText ?? attack.text }}</small></p>
                }
              </div>
            }
          </div>
        </article>
      }
    </section>
  `,
  styles: `
    .secondary{background:#0f172a}.cards-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(250px,1fr));gap:1rem;margin-top:1rem}.card-tile{background:var(--panel-solid);border:1px solid var(--line);border-radius:22px;overflow:hidden;box-shadow:0 12px 28px rgba(15,23,42,.08)}img,.placeholder{width:100%;height:260px;object-fit:contain;background:#dbeafe}.placeholder{display:grid;place-items:center;font-weight:900;font-size:3rem;color:#1d4ed8}.card-body{padding:1rem}.row{display:flex;justify-content:space-between;gap:.6rem;align-items:start}h3{margin:0}.attacks{border-top:1px solid var(--line);margin-top:.8rem;padding-top:.5rem}small{color:var(--muted)}
  `
})
export class CardsComponent implements OnInit {
  readonly cards = signal<Card[]>([]);
  readonly loading = signal(false);
  readonly syncing = signal(false);
  readonly error = signal<string | null>(null);
  search = '';
  supertype: CardType | '' = '';

  constructor(private readonly cardsApi: CardApiService) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true); this.error.set(null);
    this.cardsApi.list({ name: this.search.trim(), supertype: this.supertype })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({ next: r => this.cards.set(r.cards), error: e => this.error.set(apiErrorMessage(e)) });
  }

  sync(): void {
    this.syncing.set(true); this.error.set(null);
    this.cardsApi.sync().pipe(finalize(() => this.syncing.set(false))).subscribe({ next: () => this.load(), error: e => this.error.set(apiErrorMessage(e)) });
  }

  typeOf(card: Card): string { return card.cardType ?? card.supertype ?? 'CARD'; }
  stageOf(card: Card): string { return card.stage ?? card.subtypes?.[0] ?? '—'; }
  typesOf(card: Card): string[] { return card.pokemonTypes ?? card.types ?? []; }
}
