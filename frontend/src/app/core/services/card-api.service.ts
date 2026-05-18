import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CardType, CardsResponse } from '../models/card.model';

@Injectable({ providedIn: 'root' })
export class CardApiService {
  private readonly baseUrl = `${environment.apiBaseUrl}/cards`;

  constructor(private readonly http: HttpClient) {}

  list(filters: { name?: string; supertype?: CardType | '' } = {}): Observable<CardsResponse> {
    let params = new HttpParams();
    if (filters.name) params = params.set('name', filters.name);
    if (filters.supertype) params = params.set('supertype', filters.supertype);
    return this.http.get<CardsResponse>(this.baseUrl, { params });
  }

  sync(): Observable<{ message?: string; imported?: number; skipped?: number }> {
    return this.http.post<{ message?: string; imported?: number; skipped?: number }>(`${this.baseUrl}/sync`, null);
  }
}
