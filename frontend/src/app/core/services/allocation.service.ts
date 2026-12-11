import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AllocationOverview,
  AllocationResponse,
  CreateAllocationRequest,
  MyAllocation
} from '../models/allocation.model';

@Injectable({
  providedIn: 'root'
})
export class AllocationService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/allocations';

  getAllAllocations(): Observable<AllocationOverview[]> {
    return this.http.get<AllocationOverview[]>(this.baseUrl);
  }

  getMyAllocations(): Observable<MyAllocation[]> {
    return this.http.get<MyAllocation[]>(`${this.baseUrl}/me`);
  }

  createAllocation(payload: CreateAllocationRequest): Observable<AllocationResponse> {
    return this.http.post<AllocationResponse>(this.baseUrl, payload);
  }

  deleteAllocation(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
