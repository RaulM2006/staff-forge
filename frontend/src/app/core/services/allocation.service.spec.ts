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

  it('should create an allocation via POST /api/allocations', () => {
    const payload = {
      employeeId: 3,
      positionId: 101,
      allocationPercentage: 50,
      startDate: '2026-12-09',
      endDate: '2026-12-31'
    };

    service.createAllocation(payload).subscribe((response) => {
      expect(response.id).toBe(99);
      expect(response.remainingCapacityPercentage).toBe(40);
    });

    const req = httpMock.expectOne('/api/allocations');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(payload);
    req.flush({
      id: 99,
      employeeId: 3,
      employeeName: 'Radu Ionescu',
      positionId: 101,
      positionTitle: 'Backend Developer',
      projectId: 1,
      projectName: 'StaffForge Core',
      allocationPercentage: 50,
      remainingCapacityPercentage: 40,
      startDate: '2026-12-09',
      endDate: '2026-12-31'
    });
  });
});
