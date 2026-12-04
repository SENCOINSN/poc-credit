import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, of } from 'rxjs';
import { Client } from '../core/models/client.model';
import { MOCK_CLIENTS } from './mock-data';

const USE_MOCK = true;

@Injectable({ providedIn: 'root' })
export class ClientService {
  private readonly http = inject(HttpClient);
  private readonly base = '/clients';

  getAll(): Observable<Client[]> {
    if (USE_MOCK) {
      return of(MOCK_CLIENTS);
    }
    return this.http.get<Client[]>(this.base);
  }

  getById(id: string): Observable<Client | undefined> {
    if (USE_MOCK) {
      return of(MOCK_CLIENTS.find((c) => c.id === id));
    }
    return this.http.get<Client>(`${this.base}/${id}`);
  }
}
