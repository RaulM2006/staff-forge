import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { SkillsMatrixComponent } from './skills-matrix.component';
import { ProfileService } from '../../../core/services/profile.service';
import { SkillService } from '../../../core/services/skill.service';
import { NotificationService } from '../../../core/services/notification.service';
import { Profile } from '../../../core/models/profile.model';
import { Skill } from '../../../core/models/skill.model';

describe('SkillsMatrixComponent', () => {
  let fixture: ComponentFixture<SkillsMatrixComponent>;
  let component: SkillsMatrixComponent;
  let profileServiceSpy: jasmine.SpyObj<ProfileService>;
  let skillServiceSpy: jasmine.SpyObj<SkillService>;
  let notifySpy: jasmine.SpyObj<NotificationService>;

  const mockSkills: Skill[] = [
    { id: 1, name: 'Java', category: 'Backend' },
    { id: 2, name: 'Angular', category: 'Frontend' },
    { id: 3, name: 'Go', category: 'Backend' }
  ];

  const mockProfiles: Profile[] = [
    {
      id: 1,
      userId: 10,
      email: 'daria@staffforge.com',
      firstName: 'Daria',
      lastName: 'Voicu',
      role: 'EMPLOYEE',
      jobTitle: 'Java Backend Engineer',
      department: 'Engineering',
      seniorityLevel: 'SENIOR',
      capacityPercentage: 100,
      skills: [
        { id: 11, skillId: 1, skillName: 'Java', proficiencyLevel: 'EXPERT', yearsOfExperience: 7 }
      ]
    },
    {
      id: 2,
      userId: 11,
      email: 'ana@staffforge.com',
      firstName: 'Ana',
      lastName: 'Constantin',
      role: 'EMPLOYEE',
      jobTitle: 'Senior Frontend Engineer',
      department: 'Product',
      seniorityLevel: 'SENIOR',
      capacityPercentage: 20,
      skills: [
        { id: 12, skillId: 2, skillName: 'Angular', proficiencyLevel: 'EXPERT', yearsOfExperience: 6 },
        { id: 13, skillId: 1, skillName: 'Java', proficiencyLevel: 'INTERMEDIATE', yearsOfExperience: 2 }
      ]
    }
  ];

  beforeEach(async () => {
    profileServiceSpy = jasmine.createSpyObj<ProfileService>('ProfileService', [
      'getAllProfiles',
      'getEmployeeResume',
      'openResumeBlob'
    ]);
    skillServiceSpy = jasmine.createSpyObj<SkillService>('SkillService', ['getSkills']);
    notifySpy = jasmine.createSpyObj<NotificationService>('NotificationService', [
      'success',
      'error',
      'warning'
    ]);

    profileServiceSpy.getAllProfiles.and.returnValue(of(mockProfiles));
    skillServiceSpy.getSkills.and.returnValue(of(mockSkills));

    await TestBed.configureTestingModule({
      imports: [SkillsMatrixComponent],
      providers: [
        { provide: ProfileService, useValue: profileServiceSpy },
        { provide: SkillService, useValue: skillServiceSpy },
        { provide: NotificationService, useValue: notifySpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(SkillsMatrixComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads profiles and skills and computes matrix KPIs', () => {
    expect(component.profiles().length).toBe(2);
    expect(component.skills().length).toBe(3);
    expect(component.coveredSkillsCount()).toBe(2);
    expect(component.expertCompetenciesCount()).toBe(2);
    expect(component.lowCoverageSkillsCount()).toBe(2); // Angular (1) and Go (0)
  });

  it('filters by category, minimum proficiency, and availability', () => {
    component.categoryFilter.set('Frontend');
    fixture.detectChanges();
    expect(component.filteredSkills().map((s) => s.name)).toEqual(['Angular']);

    component.resetFilters();
    component.minProficiency.set('EXPERT');
    component.onlyAvailable.set(true);
    fixture.detectChanges();

    expect(component.filteredProfiles().map((p) => p.firstName)).toEqual(['Daria']);
    expect(component.getCellSkill(1, 1)?.proficiencyLevel).toBe('EXPERT');
    expect(component.getCellSkill(2, 1)).toBeNull();
  });

  it('switches to Coverage & Gaps view and displays skill gaps', () => {
    component.viewMode.set('COVERAGE');
    fixture.detectChanges();

    const grid = fixture.nativeElement.querySelector('#skills-coverage-grid');
    expect(grid).toBeTruthy();
    expect(grid.textContent).toContain('Go');
    expect(grid.textContent).toContain('Skill gap');
  });

  it('handles API error cleanly', () => {
    profileServiceSpy.getAllProfiles.and.returnValue(throwError(() => new Error('500')));
    component.loadMatrix();
    fixture.detectChanges();

    expect(component.errorMessage()).toBeTruthy();
    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeTruthy();
  });
});
