import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CreateDeckRequest, Deck, DeckValidationResult } from '../models/deck.model';

@Injectable({ providedIn: 'root' })
export class DeckApiService {
  private readonly baseUrl = environment.apiBaseUrl;

  constructor(private readonly http: HttpClient) {}

  create(playerId: string, request: CreateDeckRequest): Observable<Deck> {
    return this.http.post<Deck>(`${this.baseUrl}/players/${playerId}/decks`, request);
  }

  list(playerId: string): Observable<Deck[]> {
    return this.http.get<Deck[]>(`${this.baseUrl}/players/${playerId}/decks`);
  }

  get(playerId: string, deckId: string): Observable<Deck> {
    return this.http.get<Deck>(`${this.baseUrl}/players/${playerId}/decks/${deckId}`);
  }

  validate(playerId: string, deckId: string): Observable<DeckValidationResult> {
    return this.http.post<DeckValidationResult>(`${this.baseUrl}/players/${playerId}/decks/${deckId}/validate`, null);
  }
}
