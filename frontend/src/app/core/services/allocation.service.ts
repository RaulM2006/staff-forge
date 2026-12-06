import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { MyAllocation } from '../models/allocation.model';

@Injectable({
  providedIn: 'root'
})
export class AllocationService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/allocations';

  getMyAllocations(): Observable<MyAllocation[]> {
    return this.http.get<MyAllocation[]>(`${this.baseUrl}/me`);
  }
}
