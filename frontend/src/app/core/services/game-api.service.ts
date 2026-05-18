import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { GameAction, GameLogEntry, GameStateView } from '../models/game.model';

@Injectable({ providedIn: 'root' })
export class GameApiService {
  private readonly baseUrl = `${environment.apiBaseUrl}/games`;

  constructor(private readonly http: HttpClient) {}

  create(playerId: string, deckId: string): Observable<GameStateView> {
    return this.http.post<GameStateView>(this.baseUrl, { playerId, deckId });
  }

  join(gameId: string, playerId: string, deckId: string): Observable<GameStateView> {
    return this.http.post<GameStateView>(`${this.baseUrl}/${gameId}/join`, { playerId, deckId });
  }

  state(gameId: string, viewerId: string): Observable<GameStateView> {
    return this.http.get<GameStateView>(`${this.baseUrl}/${gameId}/state`, {
      params: new HttpParams().set('viewerId', viewerId)
    });
  }

  log(gameId: string): Observable<{ entries: GameLogEntry[] }> {
    return this.http.get<{ entries: GameLogEntry[] }>(`${this.baseUrl}/${gameId}/log`);
  }

  action(gameId: string, action: GameAction): Observable<GameStateView> {
    return this.http.post<GameStateView>(`${this.baseUrl}/${gameId}/actions`, action);
  }
}
