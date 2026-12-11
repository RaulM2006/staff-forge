import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { of, throwError } from 'rxjs';

import { AllocationResponse } from '../../../core/models/allocation.model';
import { EngineerMatch, Project, ProjectPosition } from '../../../core/models/project.model';
import { AllocationService } from '../../../core/services/allocation.service';
import { NotificationService } from '../../../core/services/notification.service';
import { ProjectService } from '../../../core/services/project.service';
import { SmartMatchModalComponent } from './smart-match-modal.component';

describe('SmartMatchModalComponent', () => {
  let component: SmartMatchModalComponent;
  let fixture: ComponentFixture<SmartMatchModalComponent>;
  let projectServiceSpy: jasmine.SpyObj<ProjectService>;
  let allocationServiceSpy: jasmine.SpyObj<AllocationService>;
  let notifySpy: jasmine.SpyObj<NotificationService>;

  const mockProject: Project = {
    id: 1,
    name: 'StaffForge Core',
    description: 'Allocation platform',
    startDate: '2026-01-10',
    endDate: '2026-12-31',
    status: 'ACTIVE',
    positions: []
  };

  const mockPosition: ProjectPosition = {
    id: 101,
    title: 'Backend Java Engineer',
    description: 'Spring Boot',
    seniorityLevel: 'SENIOR'
  };

  const mockMatches: EngineerMatch[] = [
    {
      rank: 1,
      userId: 10,
      profileId: 20,
      firstName: 'Radu',
      lastName: 'Ionescu',
      email: 'radu@staffforge.com',
      jobTitle: 'Senior Java Developer',
      department: 'Engineering',
      seniorityLevel: 'SENIOR',
      availableCapacityPercentage: 80,
      matchedSkillsCount: 3,
      requiredSkillsCount: 3,
      matchedSkills: ['Java', 'Spring Boot', 'PostgreSQL'],
      benchDays: 14,
      skillMatchScore: 100,
      experienceProximityScore: 100,
      benchTimeScore: 100,
      finalScore: 100
    },
    {
      rank: 2,
      userId: 11,
      profileId: 21,
      firstName: 'Elena',
      lastName: 'Dumitrescu',
      email: 'elena@staffforge.com',
      jobTitle: 'Backend Developer',
      department: 'Engineering',
      seniorityLevel: 'MID',
      availableCapacityPercentage: 50,
      matchedSkillsCount: 2,
      requiredSkillsCount: 3,
      matchedSkills: ['Java', 'PostgreSQL'],
      benchDays: 5,
      skillMatchScore: 66.67,
      experienceProximityScore: 66.67,
      benchTimeScore: 35.71,
      finalScore: 60.48
    }
  ];

  beforeEach(async () => {
    projectServiceSpy = jasmine.createSpyObj('ProjectService', ['getPositionMatches']);
    allocationServiceSpy = jasmine.createSpyObj('AllocationService', ['createAllocation']);
    notifySpy = jasmine.createSpyObj('NotificationService', ['success', 'error', 'warning', 'info', 'dismiss']);

    projectServiceSpy.getPositionMatches.and.returnValue(of(mockMatches));

    await TestBed.configureTestingModule({
      imports: [SmartMatchModalComponent],
      providers: [
        { provide: ProjectService, useValue: projectServiceSpy },
        { provide: AllocationService, useValue: allocationServiceSpy },
        { provide: NotificationService, useValue: notifySpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(SmartMatchModalComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('project', mockProject);
    fixture.componentRef.setInput('position', mockPosition);
    fixture.detectChanges();
  });

  it('should load ranked engineer matches on init and render them in the modal', () => {
    expect(projectServiceSpy.getPositionMatches).toHaveBeenCalledWith(101);
    expect(component.isLoading()).toBeFalse();
    expect(component.matches().length).toBe(2);

    const cards = fixture.debugElement.queryAll(By.css('[data-match-user-id]'));
    expect(cards.length).toBe(2);
    expect(cards[0].nativeElement.textContent).toContain('Radu Ionescu');
    expect(cards[0].nativeElement.textContent).toContain('100% Match');
    expect(cards[0].nativeElement.textContent).toContain('Spring Boot');
    expect(component.getAllocationPercentage(10)).toBe(80);
    expect(component.getAllocationPercentage(11)).toBe(50);
  });

  it('should allocate an engineer via AllocationService and update UI state', () => {
    const response: AllocationResponse = {
      id: 500,
      employeeId: 10,
      employeeName: 'Radu Ionescu',
      positionId: 101,
      positionTitle: 'Backend Java Engineer',
      projectId: 1,
      projectName: 'StaffForge Core',
      allocationPercentage: 50,
      remainingCapacityPercentage: 30,
      startDate: '2026-12-09',
      endDate: '2026-12-31'
    };
    allocationServiceSpy.createAllocation.and.returnValue(of(response));

    component.setAllocationPercentage(10, 50);
    component.startDate.set('2026-12-09');
    component.endDate.set('2026-12-31');

    const allocateBtn = fixture.debugElement.query(By.css('[data-allocate-btn="10"]'));
    allocateBtn.nativeElement.click();
    fixture.detectChanges();

    expect(allocationServiceSpy.createAllocation).toHaveBeenCalledWith({
      employeeId: 10,
      positionId: 101,
      allocationPercentage: 50,
      startDate: '2026-12-09',
      endDate: '2026-12-31'
    });
    expect(component.isAllocated(10)).toBeTrue();
    expect(component.matches()[0].availableCapacityPercentage).toBe(30);
    expect(fixture.debugElement.query(By.css('[data-allocated-badge="10"]'))).toBeTruthy();
    expect(notifySpy.success).toHaveBeenCalledWith(jasmine.stringContaining('Radu Ionescu'));
  });

  it('should show inline error if requested allocation exceeds available capacity', () => {
    component.setAllocationPercentage(11, 90); // Elena only has 50%
    component.onAllocate(mockMatches[1]);
    fixture.detectChanges();

    expect(allocationServiceSpy.createAllocation).not.toHaveBeenCalled();
    expect(component.actionError()).toContain('only has 50% capacity available');
    expect(fixture.debugElement.query(By.css('#smart-match-action-error'))).toBeTruthy();
  });

  it('should show inline error when backend returns 409 conflict on allocation', () => {
    allocationServiceSpy.createAllocation.and.returnValue(
      throwError(() => new HttpErrorResponse({
        status: 409,
        statusText: 'Conflict',
        error: { message: 'Employee 10 is already allocated to position 101' }
      }))
    );

    component.onAllocate(mockMatches[0]);
    fixture.detectChanges();

    expect(component.isAllocated(10)).toBeFalse();
    expect(component.actionError()).toContain('already allocated');
  });

  it('should show empty state when no engineers match', () => {
    projectServiceSpy.getPositionMatches.and.returnValue(of([]));
    component.loadMatches();
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('#smart-match-empty'))).toBeTruthy();
  });

  it('should show load error with retry button when Smart Match API fails', () => {
    projectServiceSpy.getPositionMatches.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 500, statusText: 'Server Error' }))
    );
    component.loadMatches();
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('#smart-match-load-error'))).toBeTruthy();
  });
});
