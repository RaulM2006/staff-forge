import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AnalyticsSummary } from '../models/analytics.model';
import { AnalyticsService } from './analytics.service';

describe('AnalyticsService', () => {
  let service: AnalyticsService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AnalyticsService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('requests the analytics summary from the API', () => {
    const body: AnalyticsSummary = {
      utilization: {
        utilizationRate: 50,
        totalAllocatedPercentage: 100,
        totalCapacityPercentage: 200,
        totalEngineers: 4,
        allocatedEngineers: 3
      },
      bench: { benchCount: 1, totalEngineers: 4, benchPercentage: 25 },
      topDemandedSkills: [{ skillId: 1, skillName: 'Java', category: 'Backend', demandCount: 3 }]
    };

    let result: AnalyticsSummary | undefined;
    service.getSummary().subscribe((summary) => (result = summary));

    const req = httpMock.expectOne('/api/analytics/summary');
    expect(req.request.method).toBe('GET');
    req.flush(body);

    expect(result).toEqual(body);
  });
});