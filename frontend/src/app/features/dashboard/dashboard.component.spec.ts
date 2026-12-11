import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { signal } from '@angular/core';
import { DashboardComponent } from './dashboard.component';
import { AuthService } from '../../core/services/auth.service';
import { ProfileService } from '../../core/services/profile.service';
import { AllocationService } from '../../core/services/allocation.service';
import { ProjectService } from '../../core/services/project.service';
import { AnalyticsService } from '../../core/services/analytics.service';
import { Role, User } from '../../core/models/user.model';
import { Profile } from '../../core/models/profile.model';
import { MyAllocation } from '../../core/models/allocation.model';
import { Project } from '../../core/models/project.model';
import { AnalyticsSummary } from '../../core/models/analytics.model';

describe('DashboardComponent', () => {
  let currentUserSignal = signal<User | null>({
    id: 1,
    email: 'admin@staffforge.com',
    firstName: 'Alex',
    lastName: 'Admin',
    role: Role.ADMIN
  });

  let profileServiceSpy: jasmine.SpyObj<ProfileService>;
  let allocationServiceSpy: jasmine.SpyObj<AllocationService>;
  let projectServiceSpy: jasmine.SpyObj<ProjectService>;
  let analyticsServiceSpy: jasmine.SpyObj<AnalyticsService>;

  const mockProfile: Profile = {
    id: 1,
    userId: 1,
    email: 'admin@staffforge.com',
    firstName: 'Alex',
    lastName: 'Admin',
    role: 'ADMIN',
    jobTitle: 'System Administrator',
    department: 'Operations',
    seniorityLevel: 'LEAD',
    capacityPercentage: 80,
    resumeUrl: 'resumes/1/cv.pdf',
    skills: [
      {
        id: 10,
        skillId: 1,
        skillName: 'Java',
        skillCategory: 'Backend',
        proficiencyLevel: 'EXPERT',
        yearsOfExperience: 7
      }
    ]
  };

  const mockBenchProfile: Profile = {
    id: 2,
    userId: 2,
    email: 'bench@staffforge.com',
    firstName: 'Daria',
    lastName: 'Voicu',
    role: 'EMPLOYEE',
    jobTitle: 'Java Backend Engineer',
    department: 'Engineering',
    seniorityLevel: 'SENIOR',
    capacityPercentage: 100,
    resumeUrl: null,
    skills: []
  };

  const mockMyAllocations: MyAllocation[] = [
    {
      id: 101,
      projectId: 10,
      projectName: 'Phoenix Core Banking',
      projectDescription: 'Core platform',
      projectStatus: 'ACTIVE',
      projectManagerName: 'Maria Popescu',
      projectManagerEmail: 'pm@staffforge.com',
      positionId: 20,
      positionTitle: 'Lead Architect',
      seniorityLevel: 'LEAD',
      allocationPercentage: 40,
      startDate: '2026-01-01',
      endDate: null
    }
  ];

  const mockProjects: Project[] = [
    {
      id: 10,
      name: 'Phoenix Core Banking',
      description: 'Core banking',
      startDate: '2026-01-01',
      endDate: null,
      status: 'ACTIVE',
      positions: [
        { id: 20, title: 'Lead Architect', description: null, seniorityLevel: 'LEAD' }
      ]
    }
  ];

  const mockAnalytics: AnalyticsSummary = {
    utilization: {
      utilizationRate: 62.5,
      totalAllocatedPercentage: 125,
      totalCapacityPercentage: 200,
      totalEngineers: 2,
      allocatedEngineers: 1
    },
    bench: {
      benchCount: 1,
      totalEngineers: 2,
      benchPercentage: 50
    },
    topDemandedSkills: [
      { skillId: 1, skillName: 'Java', category: 'Backend', demandCount: 3 }
    ]
  };

  async function createComponent(role: Role): Promise<ComponentFixture<DashboardComponent>> {
    currentUserSignal.set({
      id: 1,
      email: 'user@staffforge.com',
      firstName: role === Role.EMPLOYEE ? 'Radu' : 'Alex',
      lastName: 'User',
      role
    });

    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { currentUser: currentUserSignal.asReadonly() }
        },
        { provide: ProfileService, useValue: profileServiceSpy },
        { provide: AllocationService, useValue: allocationServiceSpy },
        { provide: ProjectService, useValue: projectServiceSpy },
        { provide: AnalyticsService, useValue: analyticsServiceSpy }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => {
    profileServiceSpy = jasmine.createSpyObj<ProfileService>('ProfileService', [
      'getMyProfile',
      'getAllProfiles'
    ]);
    allocationServiceSpy = jasmine.createSpyObj<AllocationService>('AllocationService', [
      'getMyAllocations',
      'getAllAllocations'
    ]);
    projectServiceSpy = jasmine.createSpyObj<ProjectService>('ProjectService', ['getProjects']);
    analyticsServiceSpy = jasmine.createSpyObj<AnalyticsService>('AnalyticsService', ['getSummary']);

    profileServiceSpy.getMyProfile.and.returnValue(of(mockProfile));
    profileServiceSpy.getAllProfiles.and.returnValue(of([mockProfile, mockBenchProfile]));
    allocationServiceSpy.getMyAllocations.and.returnValue(of(mockMyAllocations));
    allocationServiceSpy.getAllAllocations.and.returnValue(of([]));
    projectServiceSpy.getProjects.and.returnValue(of(mockProjects));
    analyticsServiceSpy.getSummary.and.returnValue(of(mockAnalytics));
  });

  it('renders workforce KPIs, active projects, and top skills for ADMIN', async () => {
    const fixture = await createComponent(Role.ADMIN);
    const el = fixture.nativeElement as HTMLElement;

    expect(el.querySelector('#dashboard-greeting')?.textContent).toContain('Welcome back, Alex');
    expect(el.querySelector('#workforce-kpis')).toBeTruthy();
    expect(el.textContent).toContain('Phoenix Core Banking');
    expect(el.textContent).toContain('Java');
    expect(analyticsServiceSpy.getSummary).toHaveBeenCalledTimes(1);
    expect(profileServiceSpy.getAllProfiles).toHaveBeenCalledTimes(1);
  });

  it('renders personal employee KPIs and avoids management endpoints for EMPLOYEE', async () => {
    const fixture = await createComponent(Role.EMPLOYEE);
    const el = fixture.nativeElement as HTMLElement;

    expect(el.querySelector('#dashboard-greeting')?.textContent).toContain('Welcome back, Radu');
    expect(el.querySelector('#employee-kpis')).toBeTruthy();
    expect(el.textContent).toContain('40%');
    expect(el.textContent).toContain('60%');
    expect(el.textContent).toContain('Phoenix Core Banking');
    expect(analyticsServiceSpy.getSummary).not.toHaveBeenCalled();
    expect(profileServiceSpy.getAllProfiles).not.toHaveBeenCalled();
    expect(projectServiceSpy.getProjects).not.toHaveBeenCalled();
  });

  it('renders bench talent without calling analytics summary for RESOURCE_MANAGER', async () => {
    const fixture = await createComponent(Role.RESOURCE_MANAGER);
    const el = fixture.nativeElement as HTMLElement;

    expect(el.querySelector('#workforce-kpis')).toBeTruthy();
    expect(el.textContent).toContain('Daria Voicu');
    expect(analyticsServiceSpy.getSummary).not.toHaveBeenCalled();
    expect(profileServiceSpy.getAllProfiles).toHaveBeenCalledTimes(1);
  });

  it('handles missing personal profile gracefully while showing warning if required calls fail', async () => {
    profileServiceSpy.getMyProfile.and.returnValue(throwError(() => new Error('404')));
    allocationServiceSpy.getMyAllocations.and.returnValue(throwError(() => new Error('500')));

    const fixture = await createComponent(Role.EMPLOYEE);
    const el = fixture.nativeElement as HTMLElement;

    expect(fixture.componentInstance.errorMessage()).toContain('could not be loaded');
    expect(el.querySelector('[role="alert"]')).toBeTruthy();
  });
});
