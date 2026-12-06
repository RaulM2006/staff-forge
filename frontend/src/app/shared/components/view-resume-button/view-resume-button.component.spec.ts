import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { By } from '@angular/platform-browser';
import { of, throwError } from 'rxjs';
import { ViewResumeButtonComponent } from './view-resume-button.component';
import { ProfileService } from '../../../core/services/profile.service';

describe('ViewResumeButtonComponent', () => {
  let component: ViewResumeButtonComponent;
  let fixture: ComponentFixture<ViewResumeButtonComponent>;
  let profileServiceSpy: jasmine.SpyObj<ProfileService>;

  beforeEach(async () => {
    profileServiceSpy = jasmine.createSpyObj('ProfileService', [
      'getEmployeeResume',
      'openResumeBlob'
    ]);

    await TestBed.configureTestingModule({
      imports: [ViewResumeButtonComponent],
      providers: [{ provide: ProfileService, useValue: profileServiceSpy }]
    }).compileComponents();

    fixture = TestBed.createComponent(ViewResumeButtonComponent);
    component = fixture.componentInstance;
    component.userId = 42;
    fixture.detectChanges();
  });

  it('should fetch the engineer resume by userId and open it in a new tab', () => {
    const fakeBlob = new Blob(['%PDF-1.4'], { type: 'application/pdf' });
    profileServiceSpy.getEmployeeResume.and.returnValue(of(fakeBlob));
    profileServiceSpy.openResumeBlob.and.returnValue(true);

    const button = fixture.debugElement.query(By.css('[data-testid="view-resume-button"]'));
    button.nativeElement.click();

    expect(profileServiceSpy.getEmployeeResume).toHaveBeenCalledWith(42);
    expect(profileServiceSpy.openResumeBlob).toHaveBeenCalledWith(fakeBlob);
    expect(component.errorMessage()).toBeNull();
  });

  it('should display and emit an error message when resume is not found (404)', () => {
    const emittedErrors: string[] = [];
    component.resumeError.subscribe((err) => emittedErrors.push(err));

    profileServiceSpy.getEmployeeResume.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 404, statusText: 'Not Found' }))
    );

    component.onViewResume();
    fixture.detectChanges();

    expect(component.errorMessage()).toBe('No resume uploaded for this engineer.');
    expect(emittedErrors).toEqual(['No resume uploaded for this engineer.']);
    expect(fixture.debugElement.query(By.css('[data-testid="view-resume-error"]'))).toBeTruthy();
  });

  it('should disable button and avoid API calls when hasResume is false', () => {
    component.hasResume = false;
    fixture.detectChanges();

    const button = fixture.debugElement.query(By.css('[data-testid="view-resume-button"]')).nativeElement;
    expect(button.disabled).toBeTrue();

    component.onViewResume();
    expect(profileServiceSpy.getEmployeeResume).not.toHaveBeenCalled();
  });
});