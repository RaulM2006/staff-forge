import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { of, throwError } from 'rxjs';
import { ProjectsComponent } from './projects.component';
import { ProjectService } from '../../core/services/project.service';
import { AllocationService } from '../../core/services/allocation.service';
import { NotificationService } from '../../core/services/notification.service';
import { Project, ProjectPosition } from '../../core/models/project.model';

describe('ProjectsComponent', () => {
  let component: ProjectsComponent;
  let fixture: ComponentFixture<ProjectsComponent>;
  let projectServiceSpy: jasmine.SpyObj<ProjectService>;
  let notifySpy: jasmine.SpyObj<NotificationService>;

  const initialProjects: Project[] = [
    {
      id: 1,
      name: 'StaffForge Core',
      description: 'Internal allocation platform',
      startDate: '2026-01-10',
      endDate: '2026-12-31',
      status: 'ACTIVE',
      positions: [
        { id: 101, title: 'Backend Java Engineer', description: 'Spring Boot', seniorityLevel: 'SENIOR' }
      ]
    },
    {
      id: 2,
      name: 'Mobile Companion',
      description: 'iOS and Android app',
      startDate: '2026-06-01',
      endDate: null,
      status: 'PLANNED',
      positions: [
        { id: 102, title: 'Flutter Developer', description: null, seniorityLevel: 'MID' }
      ]
    }
  ];

  beforeEach(async () => {
    projectServiceSpy = jasmine.createSpyObj('ProjectService', ['getProjects', 'createProject', 'addPosition', 'getPositionMatches']);
    const allocationServiceSpy = jasmine.createSpyObj('AllocationService', ['createAllocation', 'getMyAllocations']);
    notifySpy = jasmine.createSpyObj('NotificationService', ['success', 'error', 'warning', 'info', 'dismiss']);
    projectServiceSpy.getProjects.and.returnValue(of(initialProjects));
    projectServiceSpy.getPositionMatches.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [ProjectsComponent],
      providers: [
        { provide: ProjectService, useValue: projectServiceSpy },
        { provide: AllocationService, useValue: allocationServiceSpy },
        { provide: NotificationService, useValue: notifySpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ProjectsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create, fetch projects, and default filter to ACTIVE projects', () => {
    expect(component).toBeTruthy();
    expect(projectServiceSpy.getProjects).toHaveBeenCalled();
    expect(component.statusFilter()).toBe('ACTIVE');
    expect(component.filteredProjects().length).toBe(1);
    expect(component.filteredProjects()[0].name).toBe('StaffForge Core');

    const rows = fixture.debugElement.queryAll(By.css('#projects-table tbody tr'));
    expect(rows.length).toBe(1);
    expect(rows[0].nativeElement.textContent).toContain('Backend Java Engineer');
  });

  it('should filter by status pills and search query including tech roles', () => {
    component.statusFilter.set('ALL');
    fixture.detectChanges();
    expect(component.filteredProjects().length).toBe(2);

    component.searchQuery.set('flutter');
    fixture.detectChanges();
    expect(component.filteredProjects().length).toBe(1);
    expect(component.filteredProjects()[0].name).toBe('Mobile Companion');
  });

  it('should display error alert and retry when loading fails', () => {
    projectServiceSpy.getProjects.and.returnValue(throwError(() => new Error('Network error')));
    component.loadProjects();
    fixture.detectChanges();

    expect(component.errorMessage()).toContain('Failed to load projects');
    const retryBtn = fixture.debugElement.query(By.css('[role="alert"] button'));
    expect(retryBtn).toBeTruthy();

    projectServiceSpy.getProjects.and.returnValue(of(initialProjects));
    retryBtn.nativeElement.click();
    expect(projectServiceSpy.getProjects).toHaveBeenCalledTimes(3);
  });

  it('should validate endDate >= startDate in Create Project modal', () => {
    component.openCreateModal();
    component.createProjectForm.patchValue({
      name: 'Invalid Timeline',
      startDate: '2026-08-10',
      endDate: '2026-08-01',
      status: 'ACTIVE'
    });
    component.positionsArray.at(0).patchValue({
      title: 'QA Engineer',
      seniorityLevel: 'MID'
    });

    expect(component.createProjectForm.errors?.['dateRangeInvalid']).toBeTrue();
    component.onCreateProject();
    expect(projectServiceSpy.createProject).not.toHaveBeenCalled();
  });

  it('should create a project along with multiple required tech roles', () => {
    const createdProject: Project = {
      id: 3,
      name: 'Analytics Hub',
      description: 'BI dashboards',
      startDate: '2026-05-01',
      endDate: '2026-11-01',
      status: 'ACTIVE',
      positions: []
    };
    const pos1: ProjectPosition = { id: 201, title: 'Data Engineer', description: 'SQL', seniorityLevel: 'SENIOR' };
    const pos2: ProjectPosition = { id: 202, title: 'Angular Developer', description: null, seniorityLevel: 'MID' };

    projectServiceSpy.createProject.and.returnValue(of(createdProject));
    projectServiceSpy.addPosition.and.returnValues(of(pos1), of(pos2));

    component.openCreateModal();
    component.addPositionRow();
    expect(component.positionsArray.length).toBe(2);

    component.createProjectForm.patchValue({
      name: 'Analytics Hub',
      description: 'BI dashboards',
      startDate: '2026-05-01',
      endDate: '2026-11-01',
      status: 'ACTIVE'
    });
    component.positionsArray.at(0).patchValue({ title: 'Data Engineer', seniorityLevel: 'SENIOR', description: 'SQL' });
    component.positionsArray.at(1).patchValue({ title: 'Angular Developer', seniorityLevel: 'MID', description: '' });

    component.onCreateProject();

    expect(projectServiceSpy.createProject).toHaveBeenCalledTimes(1);
    expect(projectServiceSpy.addPosition).toHaveBeenCalledTimes(2);
    expect(component.isCreateModalOpen()).toBeFalse();
    expect(component.projects().length).toBe(3);
    expect(component.projects()[0].positions.length).toBe(2);
    expect(notifySpy.success).toHaveBeenCalled();
  });

  it('should add a tech role to an existing project', () => {
    const newPos: ProjectPosition = {
      id: 301,
      title: 'DevOps Engineer',
      description: 'Kubernetes',
      seniorityLevel: 'LEAD'
    };
    projectServiceSpy.addPosition.and.returnValue(of(newPos));

    component.openAddRoleModal(initialProjects[0]);
    component.addRoleForm.patchValue({
      title: 'DevOps Engineer',
      seniorityLevel: 'LEAD',
      description: 'Kubernetes'
    });

    component.onAddRoleToProject();

    expect(projectServiceSpy.addPosition).toHaveBeenCalledWith(1, {
      title: 'DevOps Engineer',
      seniorityLevel: 'LEAD',
      description: 'Kubernetes'
    });
    expect(component.selectedProjectForRole()).toBeNull();
    const updated = component.projects().find((p) => p.id === 1);
    expect(updated?.positions.length).toBe(2);
    expect(notifySpy.success).toHaveBeenCalled();
  });

  it('should render a Find Team button next to open positions and open the Smart Match modal', () => {
    const findTeamBtn = fixture.debugElement.query(By.css('[data-find-team-btn="101"]'));
    expect(findTeamBtn).toBeTruthy();

    findTeamBtn.nativeElement.click();
    fixture.detectChanges();

    expect(component.smartMatchTarget()).toEqual({
      project: initialProjects[0],
      position: initialProjects[0].positions[0]
    });
    expect(projectServiceSpy.getPositionMatches).toHaveBeenCalledWith(101);

    component.closeSmartMatchModal();
    fixture.detectChanges();
    expect(component.smartMatchTarget()).toBeNull();
  });
});
