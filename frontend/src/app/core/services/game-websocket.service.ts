import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable, Subject } from 'rxjs';
import { environment } from '../../../environments/environment';
import { GameAction, GameEvent, GameStateView } from '../models/game.model';

export type WebSocketConnectionState = 'disconnected' | 'prepared' | 'connected' | 'error';

@Injectable({ providedIn: 'root' })
export class GameWebSocketService {
  private readonly stateSubject = new Subject<GameStateView>();
  private readonly eventSubject = new Subject<GameEvent>();
  private readonly connectionStateSubject = new BehaviorSubject<WebSocketConnectionState>('disconnected');

  readonly state$ = this.stateSubject.asObservable();
  readonly events$ = this.eventSubject.asObservable();
  readonly connectionState$ = this.connectionStateSubject.asObservable();

  connect(gameId: string, playerId: string): Observable<GameStateView> {
    void gameId;
    void playerId;
    // Adapter preparado para STOMP/SockJS sin agregar dependencias al MVP.
    // Contrato backend: endpoint /ws, send /app/game/{gameId}/action,
    // subscribe /topic/game/{gameId}/state y /user/queue/game/{gameId}/state.
    this.connectionStateSubject.next('prepared');
    return this.state$;
  }

  sendAction(gameId: string, action: GameAction): void {
    void gameId;
    void action;
    this.eventSubject.next({
      type: 'WS_ADAPTER_NOT_CONNECTED',
      message: `Servicio preparado para ${environment.wsEndpoint}; usando REST hasta sumar cliente STOMP.`
    });
  }

  disconnect(): void {
    this.connectionStateSubject.next('disconnected');
  }
}
