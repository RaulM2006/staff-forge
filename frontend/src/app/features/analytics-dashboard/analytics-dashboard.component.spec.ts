import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NEVER, Observable, of, throwError } from 'rxjs';
import { AnalyticsSummary } from '../../core/models/analytics.model';
import { AnalyticsService } from '../../core/services/analytics.service';
import { AnalyticsDashboardComponent } from './analytics-dashboard.component';

const SUMMARY: AnalyticsSummary = {
  utilization: {
    utilizationRate: 60,
    totalAllocatedPercentage: 300,
    totalCapacityPercentage: 500,
    totalEngineers: 5,
    allocatedEngineers: 3
  },
  bench: { benchCount: 2, totalEngineers: 5, benchPercentage: 40 },
  topDemandedSkills: [
    { skillId: 1, skillName: 'Java', category: 'Backend', demandCount: 3 },
    { skillId: 2, skillName: 'Angular', category: 'Frontend', demandCount: 2 }
  ]
};

const EMPTY_SUMMARY: AnalyticsSummary = {
  utilization: {
    utilizationRate: 0,
    totalAllocatedPercentage: 0,
    totalCapacityPercentage: 0,
    totalEngineers: 0,
    allocatedEngineers: 0
  },
  bench: { benchCount: 0, totalEngineers: 0, benchPercentage: 0 },
  topDemandedSkills: []
};

describe('AnalyticsDashboardComponent', () => {
  let getSummary: jasmine.Spy<() => Observable<AnalyticsSummary>>;

  async function setup(result: Observable<AnalyticsSummary>): Promise<ComponentFixture<AnalyticsDashboardComponent>> {
    getSummary = jasmine.createSpy('getSummary').and.returnValue(result);

    await TestBed.configureTestingModule({
      imports: [AnalyticsDashboardComponent],
      providers: [{ provide: AnalyticsService, useValue: { getSummary } }]
    }).compileComponents();

    const fixture = TestBed.createComponent(AnalyticsDashboardComponent);
    fixture.detectChanges();
    return fixture;
  }

  const text = (fixture: ComponentFixture<AnalyticsDashboardComponent>) =>
    (fixture.nativeElement as HTMLElement).textContent ?? '';

  it('shows a loading skeleton while the request is pending', async () => {
    const fixture = await setup(NEVER);
    const el = fixture.nativeElement as HTMLElement;

    expect(el.querySelector('[aria-busy="true"]')).not.toBeNull();
    expect(el.querySelectorAll('canvas').length).toBe(0);
  });

  it('renders the pie and bar charts with the loaded data', async () => {
    const fixture = await setup(of(SUMMARY));
    const el = fixture.nativeElement as HTMLElement;
    const component = fixture.componentInstance;

    expect(el.querySelectorAll('canvas').length).toBe(2);
    expect(component.pieData().datasets[0].data).toEqual([3, 2]);
    expect(component.barData().labels).toEqual(['Java', 'Angular']);
    expect(component.barData().datasets[0].data).toEqual([3, 2]);
    expect(text(fixture)).toContain('60%');
    expect(text(fixture)).toContain('40%');
  });

  it('does not display the utilization rate', async () => {
    const fixture = await setup(of(SUMMARY));
    expect(text(fixture)).not.toContain('Utilization');
  });

  it('shows empty states when there is nothing to chart', async () => {
    const fixture = await setup(of(EMPTY_SUMMARY));
    const el = fixture.nativeElement as HTMLElement;

    expect(el.querySelectorAll('canvas').length).toBe(0);
    expect(text(fixture)).toContain('No engineers to show yet');
    expect(text(fixture)).toContain('No skills in use yet');
  });

  it('shows an error with a working Retry button', async () => {
    const fixture = await setup(throwError(() => new HttpErrorResponse({ status: 500 })));
    const el = fixture.nativeElement as HTMLElement;

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Failed to load analytics');
    expect(getSummary).toHaveBeenCalledTimes(1);

    getSummary.and.returnValue(of(SUMMARY));
    (el.querySelector('[role="alert"] button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(getSummary).toHaveBeenCalledTimes(2);
    expect(el.querySelector('[role="alert"]')).toBeNull();
    expect(el.querySelectorAll('canvas').length).toBe(2);
  });

  it('explains a missing permission on 403', async () => {
    const fixture = await setup(throwError(() => new HttpErrorResponse({ status: 403 })));
    expect(text(fixture)).toContain('You do not have permission to view analytics.');
  });
});