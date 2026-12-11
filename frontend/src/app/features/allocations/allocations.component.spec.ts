import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { AllocationsComponent } from './allocations.component';
import { AllocationService } from '../../core/services/allocation.service';
import { ProjectService } from '../../core/services/project.service';
import { ProfileService } from '../../core/services/profile.service';
import { NotificationService } from '../../core/services/notification.service';
import { AllocationOverview, AllocationResponse } from '../../core/models/allocation.model';
import { Project } from '../../core/models/project.model';
import { Profile } from '../../core/models/profile.model';

describe('AllocationsComponent', () => {
  let fixture: ComponentFixture<AllocationsComponent>;
  let component: AllocationsComponent;
  let allocationServiceSpy: jasmine.SpyObj<AllocationService>;
  let projectServiceSpy: jasmine.SpyObj<ProjectService>;
  let profileServiceSpy: jasmine.SpyObj<ProfileService>;
  let notifySpy: jasmine.SpyObj<NotificationService>;

  const mockAllocations: AllocationOverview[] = [
    {
      id: 1,
      employeeId: 10,
      employeeName: 'Mihai Vasilescu',
      employeeEmail: 'mihai.v@staffforge.com',
      jobTitle: 'Principal Java Architect',
      department: 'Engineering',
      employeeSeniorityLevel: 'LEAD',
      availableCapacityPercentage: 20,
      positionId: 100,
      positionTitle: 'Lead Solutions Architect',
      positionSeniorityLevel: 'LEAD',
      projectId: 50,
      projectName: 'Phoenix Core Banking',
      projectStatus: 'ACTIVE',
      projectManagerName: 'Maria Popescu',
      allocationPercentage: 80,
      startDate: '2026-01-01',
      endDate: null
    },
    {
      id: 2,
      employeeId: 11,
      employeeName: 'Daria Voicu',
      employeeEmail: 'daria.v@staffforge.com',
      jobTitle: 'Java Backend Engineer',
      department: 'Engineering',
      employeeSeniorityLevel: 'SENIOR',
      availableCapacityPercentage: 100,
      positionId: 101,
      positionTitle: 'ERP Migration Engineer',
      positionSeniorityLevel: 'SENIOR',
      projectId: 51,
      projectName: 'Atlas ERP Migration',
      projectStatus: 'COMPLETED',
      projectManagerName: 'Maria Popescu',
      allocationPercentage: 100,
      startDate: '2025-01-01',
      endDate: '2025-12-31'
    }
  ];

  const mockProjects: Project[] = [
    {
      id: 50,
      name: 'Phoenix Core Banking',
      description: 'Core banking',
      startDate: '2026-01-01',
      endDate: null,
      status: 'ACTIVE',
      positions: [
        { id: 100, title: 'Lead Solutions Architect', description: null, seniorityLevel: 'LEAD' }
      ]
    }
  ];

  const mockProfiles: Profile[] = [
    {
      id: 2,
      userId: 11,
      email: 'daria.v@staffforge.com',
      firstName: 'Daria',
      lastName: 'Voicu',
      role: 'EMPLOYEE',
      jobTitle: 'Java Backend Engineer',
      department: 'Engineering',
      seniorityLevel: 'SENIOR',
      capacityPercentage: 100,
      skills: []
    }
  ];

  beforeEach(async () => {
    allocationServiceSpy = jasmine.createSpyObj<AllocationService>('AllocationService', [
      'getAllAllocations',
      'createAllocation',
      'deleteAllocation'
    ]);
    projectServiceSpy = jasmine.createSpyObj<ProjectService>('ProjectService', ['getProjects']);
    profileServiceSpy = jasmine.createSpyObj<ProfileService>('ProfileService', ['getAllProfiles']);
    notifySpy = jasmine.createSpyObj<NotificationService>('NotificationService', [
      'success',
      'error',
      'warning'
    ]);

    allocationServiceSpy.getAllAllocations.and.returnValue(of(mockAllocations));
    projectServiceSpy.getProjects.and.returnValue(of(mockProjects));
    profileServiceSpy.getAllProfiles.and.returnValue(of(mockProfiles));

    await TestBed.configureTestingModule({
      imports: [AllocationsComponent],
      providers: [
        { provide: AllocationService, useValue: allocationServiceSpy },
        { provide: ProjectService, useValue: projectServiceSpy },
        { provide: ProfileService, useValue: profileServiceSpy },
        { provide: NotificationService, useValue: notifySpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(AllocationsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads allocations and filters CURRENT vs ALL history', () => {
    expect(component.allocations().length).toBe(2);
    expect(component.currentAllocations().length).toBe(1);
    expect(component.filteredAllocations()[0].employeeName).toBe('Mihai Vasilescu');

    component.scopeFilter.set('ALL');
    fixture.detectChanges();
    expect(component.filteredAllocations().length).toBe(2);
  });

  it('creates a new allocation from modal and refreshes list', () => {
    const createdResponse: AllocationResponse = {
      id: 99,
      employeeId: 11,
      employeeName: 'Daria Voicu',
      positionId: 100,
      positionTitle: 'Lead Solutions Architect',
      projectId: 50,
      projectName: 'Phoenix Core Banking',
      allocationPercentage: 50,
      remainingCapacityPercentage: 50,
      startDate: '2026-12-11',
      endDate: null
    };
    allocationServiceSpy.createAllocation.and.returnValue(of(createdResponse));

    component.openCreateModal();
    component.onCreateAllocation();

    expect(allocationServiceSpy.createAllocation).toHaveBeenCalledWith(
      jasmine.objectContaining({
        employeeId: 11,
        positionId: 100,
        allocationPercentage: 50
      })
    );
    expect(notifySpy.success).toHaveBeenCalled();
    expect(component.isCreateModalOpen()).toBeFalse();
  });

  it('releases an allocation after confirmation', () => {
    allocationServiceSpy.deleteAllocation.and.returnValue(of(void 0));

    component.confirmDelete(mockAllocations[0]);
    component.executeDelete();

    expect(allocationServiceSpy.deleteAllocation).toHaveBeenCalledWith(1);
    expect(notifySpy.success).toHaveBeenCalled();
    expect(component.allocationToDelete()).toBeNull();
  });

  it('shows error banner when loading allocations fails', () => {
    allocationServiceSpy.getAllAllocations.and.returnValue(throwError(() => new Error('Network error')));
    component.loadData();
    fixture.detectChanges();

    expect(component.errorMessage()).toBeTruthy();
    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeTruthy();
  });
});
