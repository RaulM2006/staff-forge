import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AllocationService } from './allocation.service';
import { MyAllocation } from '../models/allocation.model';

describe('AllocationService', () => {
  let service: AllocationService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });

    service = TestBed.inject(AllocationService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should fetch authenticated employee allocations via GET /api/allocations/me', () => {
    const mockAllocations: MyAllocation[] = [
      {
        id: 1,
        projectId: 10,
        projectName: 'StaffForge Core',
        projectDescription: 'Internal staffing platform',
        projectStatus: 'ACTIVE',
        projectManagerName: 'Maria Popescu',
        projectManagerEmail: 'pm@staffforge.com',
        positionId: 100,
        positionTitle: 'Backend Developer',
        seniorityLevel: 'MID',
        allocationPercentage: 60,
        startDate: '2026-01-15',
        endDate: null
      }
    ];

    service.getMyAllocations().subscribe((allocations) => {
      expect(allocations).toEqual(mockAllocations);
    });

    const req = httpMock.expectOne('/api/allocations/me');
    expect(req.request.method).toBe('GET');
    req.flush(mockAllocations);
  });
});
