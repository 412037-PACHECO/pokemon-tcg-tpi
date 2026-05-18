import { CommonModule } from '@angular/common';
import { Component, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { Card } from '../../core/models/card.model';
import { DeckValidationResult } from '../../core/models/deck.model';
import { apiErrorMessage } from '../../core/services/api-error';
import { CardApiService } from '../../core/services/card-api.service';
import { DeckApiService } from '../../core/services/deck-api.service';
import { EmptyStateComponent } from '../../shared/components/empty-state.component';
import { ErrorStateComponent } from '../../shared/components/error-state.component';
import { LoadingStateComponent } from '../../shared/components/loading-state.component';

interface DeckSelection { card: Card; quantity: number; }

@Component({
  selector: 'app-deck-builder',
  imports: [CommonModule, FormsModule, LoadingStateComponent, ErrorStateComponent, EmptyStateComponent],
  template: `
    <section class="grid two">
      <div class="panel">
        <h2>Deck Builder</h2>
        <div class="grid">
          <label>Player ID <input [(ngModel)]="playerId" placeholder="uuid del jugador" /></label>
          <label>Nombre del mazo <input [(ngModel)]="deckName" placeholder="Mi mazo agua" /></label>
          <div class="toolbar"><label>Buscar cartas <input [(ngModel)]="search" (keyup.enter)="loadCards()" /></label><button (click)="loadCards()" [disabled]="loadingCards()">Buscar</button></div>
        </div>
        @if (loadingCards()) { <app-loading-state label="Buscando cartas" /> }
        @if (error()) { <app-error-state [message]="error()!" /> }
        <div class="list">
          @for (card of cards(); track card.id) {
            <button class="card-row" (click)="add(card)"><span><strong>{{ card.name }}</strong><small>{{ card.cardType ?? card.supertype }} · {{ card.id }}</small></span><span>Agregar</span></button>
          }
        </div>
      </div>

      <div class="panel deck-panel">
        <div class="row"><h2>Mazo</h2><span class="badge" [class.warn]="totalCards() !== 60">{{ totalCards() }}/60</span></div>
        <p class="muted">El contador es ayuda visual. La legalidad final la confirma el backend.</p>
        @if (selection().length === 0) { <app-empty-state title="Mazo vacío" detail="Agregá cartas desde la búsqueda." /> }
        <div class="deck-list">
          @for (item of selection(); track item.card.id) {
            <div class="deck-row"><span><strong>{{ item.card.name }}</strong><small>{{ item.card.id }}</small></span><div><button (click)="remove(item.card.id)">−</button><b>{{ item.quantity }}</b><button (click)="add(item.card)">+</button></div></div>
          }
        </div>
        <div class="actions"><button (click)="save()" [disabled]="saving() || !playerId || !deckName || selection().length === 0">Guardar</button><button (click)="validate()" [disabled]="!savedDeckId() || saving()">Validar backend</button></div>
        @if (savedDeckId()) { <p class="success">Guardado: {{ savedDeckId() }}</p> }
        @if (validation()) {
          <div class="validation" [class.ok]="isValidationOk()"><strong>{{ isValidationOk() ? 'Mazo válido según backend' : 'Mazo inválido según backend' }}</strong><ul>@for (err of validation()!.errors; track err) { <li>{{ err }}</li> }</ul></div>
        }
      </div>
    </section>
  `,
  styles: `.list,.deck-list{display:grid;gap:.55rem;margin-top:1rem}.card-row,.deck-row{display:flex;justify-content:space-between;align-items:center;gap:.7rem;text-align:left;background:#f8fafc;color:var(--text);border:1px solid var(--line)}.card-row small,.deck-row small{display:block;color:var(--muted)}.row{display:flex;justify-content:space-between;align-items:center}.warn{background:#fef3c7;color:#92400e}.deck-row button{padding:.3rem .65rem}.deck-row div{display:flex;align-items:center;gap:.5rem}.actions{display:flex;gap:.7rem;margin-top:1rem}.validation{margin-top:1rem;border:1px solid #fecaca;background:#fef2f2;color:#991b1b;border-radius:16px;padding:1rem}.validation.ok{border-color:#bbf7d0;background:#f0fdf4;color:#166534}`
})
export class DeckBuilderComponent implements OnInit {
  readonly cards = signal<Card[]>([]);
  readonly selection = signal<DeckSelection[]>([]);
  readonly loadingCards = signal(false);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly savedDeckId = signal<string | null>(null);
  readonly validation = signal<DeckValidationResult | null>(null);
  playerId = '';
  deckName = 'Mazo MVP';
  search = '';

  constructor(private readonly cardsApi: CardApiService, private readonly deckApi: DeckApiService) {}

  ngOnInit(): void { this.loadCards(); }
  totalCards(): number { return this.selection().reduce((sum, item) => sum + item.quantity, 0); }

  add(card: Card): void {
    this.selection.update(items => {
      const existing = items.find(i => i.card.id === card.id);
      return existing ? items.map(i => i.card.id === card.id ? { ...i, quantity: i.quantity + 1 } : i) : [...items, { card, quantity: 1 }];
    });
    this.validation.set(null);
  }

  remove(cardId: string): void {
    this.selection.update(items => items.flatMap(i => i.card.id !== cardId ? [i] : i.quantity > 1 ? [{ ...i, quantity: i.quantity - 1 }] : []));
    this.validation.set(null);
  }

  loadCards(): void {
    this.loadingCards.set(true); this.error.set(null);
    this.cardsApi.list({ name: this.search.trim() }).pipe(finalize(() => this.loadingCards.set(false))).subscribe({ next: r => this.cards.set(r.cards), error: e => this.error.set(apiErrorMessage(e)) });
  }

  save(): void {
    this.saving.set(true); this.error.set(null);
    this.deckApi.create(this.playerId, { name: this.deckName, cards: this.selection().map(i => ({ cardId: i.card.id, quantity: i.quantity })) })
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({ next: deck => { this.savedDeckId.set(deck.id); this.validation.set({ isValid: deck.isValid ?? deck.valid, errors: deck.validationErrors ?? [] }); }, error: e => this.error.set(apiErrorMessage(e)) });
  }

  validate(): void {
    const id = this.savedDeckId(); if (!id) return;
    this.saving.set(true); this.error.set(null);
    this.deckApi.validate(this.playerId, id).pipe(finalize(() => this.saving.set(false))).subscribe({ next: v => this.validation.set(v), error: e => this.error.set(apiErrorMessage(e)) });
  }

  isValidationOk(): boolean { const v = this.validation(); return Boolean(v && (v.isValid ?? v.valid)); }
}
