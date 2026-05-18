import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { CardApiService } from '../../core/services/card-api.service';
import { DeckApiService } from '../../core/services/deck-api.service';
import { DeckBuilderComponent } from './deck-builder.component';

describe('DeckBuilderComponent', () => {
  it('calculates the visual card counter only for UX', async () => {
    await TestBed.configureTestingModule({
      imports: [DeckBuilderComponent],
      providers: [
        { provide: CardApiService, useValue: { list: () => of({ cards: [], totalCount: 0, page: 0, size: 0 }) } },
        { provide: DeckApiService, useValue: { create: () => of({ id: 'deck-1', name: 'x', cards: [] }), validate: () => of({ valid: false, errors: [] }) } }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(DeckBuilderComponent);
    const component = fixture.componentInstance;
    component.add({ id: 'xy1-1', name: 'Froakie', cardType: 'POKEMON' });
    component.add({ id: 'xy1-1', name: 'Froakie', cardType: 'POKEMON' });

    expect(component.totalCards()).toBe(2);
  });
});
