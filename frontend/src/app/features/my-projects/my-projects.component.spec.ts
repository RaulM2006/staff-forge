import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { MyProjectsComponent } from './my-projects.component';
import { AllocationService } from '../../core/services/allocation.service';
import { MyAllocation } from '../../core/models/allocation.model';

describe('MyProjectsComponent', () => {
  let fixture: ComponentFixture<MyProjectsComponent>;
  let component: MyProjectsComponent;
  let allocationServiceSpy: jasmine.SpyObj<AllocationService>;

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
    },
    {
      id: 2,
      projectId: 11,
      projectName: 'Analytics Portal',
      projectDescription: 'BI dashboards',
      projectStatus: 'PLANNED',
      projectManagerName: null,
      projectManagerEmail: null,
      positionId: 101,
      positionTitle: 'Fullstack Engineer',
      seniorityLevel: 'SENIOR',
      allocationPercentage: 25,
      startDate: '2026-03-01',
      endDate: null
    },
    {
      id: 3,
      projectId: 12,
      projectName: 'Legacy Migration',
      projectDescription: 'Completed migration',
      projectStatus: 'COMPLETED',
      projectManagerName: 'Alex Admin',
      projectManagerEmail: 'admin@staffforge.com',
      positionId: 102,
      positionTitle: 'Java Consultant',
      seniorityLevel: 'SENIOR',
      allocationPercentage: 50,
      startDate: '2025-01-01',
      endDate: '2025-12-31'
    }
  ];

  beforeEach(async () => {
    allocationServiceSpy = jasmine.createSpyObj<AllocationService>('AllocationService', [
      'getMyAllocations'
    ]);
    allocationServiceSpy.getMyAllocations.and.returnValue(of(mockAllocations));

    await TestBed.configureTestingModule({
      imports: [MyProjectsComponent],
      providers: [{ provide: AllocationService, useValue: allocationServiceSpy }]
    }).compileComponents();

    fixture = TestBed.createComponent(MyProjectsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create and load current allocations by default', () => {
    expect(component).toBeTruthy();
    expect(allocationServiceSpy.getMyAllocations).toHaveBeenCalledTimes(1);
    expect(component.currentAllocations().length).toBe(2);
    expect(component.filteredAllocations().length).toBe(2);
    expect(component.totalCurrentAllocation()).toBe(85);
    expect(component.remainingCapacity()).toBe(15);
  });

  it('should render project name, PM name (or Unassigned), and allocation percentage', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('StaffForge Core');
    expect(compiled.textContent).toContain('Maria Popescu');
    expect(compiled.textContent).toContain('60%');
    expect(compiled.textContent).toContain('Analytics Portal');
    expect(compiled.textContent).toContain('Unassigned');
    expect(compiled.textContent).toContain('25%');
    expect(compiled.textContent).not.toContain('Legacy Migration');
  });

  it('should show completed assignments when switching to ALL filter', () => {
    component.viewFilter.set('ALL');
    fixture.detectChanges();

    expect(component.filteredAllocations().length).toBe(3);
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Legacy Migration');
  });

  it('should filter assignments by search query across project, PM, and role', () => {
    component.searchQuery.set('Maria');
    fixture.detectChanges();

    expect(component.filteredAllocations().length).toBe(1);
    expect(component.filteredAllocations()[0].projectName).toBe('StaffForge Core');
  });

  it('should show empty state when employee has no allocations', () => {
    allocationServiceSpy.getMyAllocations.and.returnValue(of([]));
    component.loadMyAllocations();
    fixture.detectChanges();

    const emptyState = fixture.nativeElement.querySelector('#my-projects-empty-state');
    expect(emptyState).toBeTruthy();
    expect(emptyState.textContent).toContain('No project assignments yet');
  });

  it('should display error alert and allow retrying on API failure', () => {
    allocationServiceSpy.getMyAllocations.and.returnValue(
      throwError(() => new Error('Server error'))
    );
    component.loadMyAllocations();
    fixture.detectChanges();

    expect(component.errorMessage()).toBeTruthy();
    const retryBtn = fixture.nativeElement.querySelector('#retry-my-projects-button') as HTMLButtonElement;
    expect(retryBtn).toBeTruthy();

    allocationServiceSpy.getMyAllocations.and.returnValue(of(mockAllocations));
    retryBtn.click();
    fixture.detectChanges();

    expect(component.errorMessage()).toBeNull();
    expect(component.allocations().length).toBe(3);
  });
});
