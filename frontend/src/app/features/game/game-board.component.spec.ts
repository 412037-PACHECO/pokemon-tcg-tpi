import { TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';
import { BehaviorSubject, of, Subject } from 'rxjs';
import { GameApiService } from '../../core/services/game-api.service';
import { GameWebSocketService } from '../../core/services/game-websocket.service';
import { GameBoardComponent } from './game-board.component';

describe('GameBoardComponent', () => {
  it('does not render opponent hand contents when only handCount exists', async () => {
    await TestBed.configureTestingModule({
      imports: [GameBoardComponent],
      providers: [
        { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: { get: () => null } } } },
        { provide: GameApiService, useValue: { state: () => of(), log: () => of({ entries: [] }), action: () => of() } },
        { provide: GameWebSocketService, useValue: { connectionState$: new BehaviorSubject('disconnected'), state$: new Subject(), connect: () => of(), disconnect: () => undefined } }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(GameBoardComponent);
    fixture.componentInstance.state.set({
      gameId: 'game-1', status: 'ACTIVE', phase: 'MAIN',
      self: { playerId: 'p1', handCount: 1, handCardIds: ['xy1-secret'], deckCount: 40, prizeCount: 6, benchCardIds: [], discardCount: 0, activeCardId: 'xy1-1' },
      opponent: { playerId: 'p2', handCount: 3, handCardIds: [], deckCount: 40, prizeCount: 6, benchCardIds: [], discardCount: 0, activeCardId: 'xy1-2' }
    });
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Contenido de mano rival oculto');
    expect(text).toContain('xy1-secret');
    expect(text).not.toContain('xy1-hidden-opponent');
  });
});
