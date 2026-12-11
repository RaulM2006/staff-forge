import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { EmployeesComponent } from './employees.component';
import { ProfileService } from '../../core/services/profile.service';
import { NotificationService } from '../../core/services/notification.service';
import { Profile } from '../../core/models/profile.model';

describe('EmployeesComponent', () => {
  let fixture: ComponentFixture<EmployeesComponent>;
  let component: EmployeesComponent;
  let profileServiceSpy: jasmine.SpyObj<ProfileService>;
  let notifySpy: jasmine.SpyObj<NotificationService>;

  const mockProfiles: Profile[] = [
    {
      id: 1,
      userId: 10,
      email: 'daria.v@staffforge.com',
      firstName: 'Daria',
      lastName: 'Voicu',
      role: 'EMPLOYEE',
      jobTitle: 'Java Backend Engineer',
      department: 'Engineering',
      seniorityLevel: 'SENIOR',
      capacityPercentage: 100,
      bio: 'Strong Java and Spring Boot engineer.',
      resumeUrl: 'resumes/10/cv.pdf',
      skills: [
        { id: 1, skillId: 1, skillName: 'Java', proficiencyLevel: 'EXPERT', yearsOfExperience: 7 },
        { id: 2, skillId: 2, skillName: 'Spring Boot', proficiencyLevel: 'EXPERT', yearsOfExperience: 6 }
      ]
    },
    {
      id: 2,
      userId: 11,
      email: 'mihai.v@staffforge.com',
      firstName: 'Mihai',
      lastName: 'Vasilescu',
      role: 'EMPLOYEE',
      jobTitle: 'Principal Java Architect',
      department: 'Architecture',
      seniorityLevel: 'LEAD',
      capacityPercentage: 20,
      bio: 'Designs banking systems.',
      resumeUrl: null,
      skills: [
        { id: 3, skillId: 3, skillName: 'System Design', proficiencyLevel: 'EXPERT', yearsOfExperience: 9 }
      ]
    },
    {
      id: 3,
      userId: 12,
      email: 'full@staffforge.com',
      firstName: 'Vlad',
      lastName: 'Munteanu',
      role: 'EMPLOYEE',
      jobTitle: 'Frontend Developer',
      department: 'Engineering',
      seniorityLevel: 'MID',
      capacityPercentage: 0,
      bio: null,
      resumeUrl: null,
      skills: [
        { id: 4, skillId: 4, skillName: 'Angular', proficiencyLevel: 'ADVANCED', yearsOfExperience: 4 }
      ]
    }
  ];

  beforeEach(async () => {
    profileServiceSpy = jasmine.createSpyObj<ProfileService>('ProfileService', [
      'getAllProfiles',
      'getEmployeeResume',
      'openResumeBlob'
    ]);
    notifySpy = jasmine.createSpyObj<NotificationService>('NotificationService', [
      'success',
      'error',
      'warning'
    ]);

    profileServiceSpy.getAllProfiles.and.returnValue(of(mockProfiles));

    await TestBed.configureTestingModule({
      imports: [EmployeesComponent],
      providers: [
        { provide: ProfileService, useValue: profileServiceSpy },
        { provide: NotificationService, useValue: notifySpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(EmployeesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads all employee profiles and computes KPI counts', () => {
    expect(component.profiles().length).toBe(3);
    expect(component.benchCount()).toBe(1);
    expect(component.partialCount()).toBe(1);
    expect(component.resumeCount()).toBe(1);
    expect(component.departments()).toEqual(['Architecture', 'Engineering']);
  });

  it('filters by availability, department, and skill search query', () => {
    component.availabilityFilter.set('BENCH');
    fixture.detectChanges();
    expect(component.filteredProfiles().map((p) => p.email)).toEqual(['daria.v@staffforge.com']);

    component.availabilityFilter.set('ALL');
    component.departmentFilter.set('Architecture');
    fixture.detectChanges();
    expect(component.filteredProfiles().map((p) => p.email)).toEqual(['mihai.v@staffforge.com']);

    component.resetFilters();
    component.searchQuery.set('Angular');
    fixture.detectChanges();
    expect(component.filteredProfiles().map((p) => p.email)).toEqual(['full@staffforge.com']);
  });

  it('opens and closes the employee detail modal', () => {
    component.openDetailModal(mockProfiles[0]);
    fixture.detectChanges();

    const modalTitle = fixture.nativeElement.querySelector('#employee-detail-modal-title');
    expect(modalTitle?.textContent).toContain('Daria Voicu');

    component.closeDetailModal();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('#employee-detail-modal-title')).toBeNull();
  });

  it('displays error alert on API failure and retries cleanly', () => {
    profileServiceSpy.getAllProfiles.and.returnValue(throwError(() => new Error('Server error')));
    component.loadProfiles();
    fixture.detectChanges();

    expect(component.errorMessage()).toBeTruthy();
    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeTruthy();

    profileServiceSpy.getAllProfiles.and.returnValue(of(mockProfiles));
    component.loadProfiles();
    fixture.detectChanges();

    expect(component.errorMessage()).toBeNull();
    expect(component.profiles().length).toBe(3);
  });
});
