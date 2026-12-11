import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { of, throwError } from 'rxjs';

import { Role, User } from '../../../core/models/user.model';
import { AuthService, TotpSetupResponse } from '../../../core/services/auth.service';
import { NotificationService } from '../../../core/services/notification.service';
import { TwoFactorSetupComponent } from './two-factor-setup.component';

describe('TwoFactorSetupComponent', () => {
  let component: TwoFactorSetupComponent;
  let fixture: ComponentFixture<TwoFactorSetupComponent>;
  let currentUserSignal: ReturnType<typeof signal<User | null>>;
  let authServiceSpy: jasmine.SpyObj<AuthService>;
  let notifySpy: jasmine.SpyObj<NotificationService>;

  const mockAdmin: User = {
    id: 1,
    email: 'admin@staffforge.com',
    firstName: 'Alex',
    lastName: 'Admin',
    role: Role.ADMIN,
    totpEnabled: false
  };

  const mockSetupResponse: TotpSetupResponse = {
    secret: 'JBSWY3DPEHPK3PXP',
    qrCodeUri: 'otpauth://totp/StaffForge:admin%40staffforge.com?secret=JBSWY3DPEHPK3PXP&issuer=StaffForge'
  };

  beforeEach(async () => {
    currentUserSignal = signal<User | null>(mockAdmin);

    authServiceSpy = jasmine.createSpyObj(
      'AuthService',
      ['getToken', 'fetchCurrentUser', 'setupTotp', 'confirmTotp'],
      { currentUser: currentUserSignal.asReadonly() }
    );
    authServiceSpy.getToken.and.returnValue('jwt-token');
    authServiceSpy.fetchCurrentUser.and.returnValue(of(mockAdmin));

    notifySpy = jasmine.createSpyObj('NotificationService', ['success', 'error', 'warning', 'info', 'dismiss']);

    await TestBed.configureTestingModule({
      imports: [TwoFactorSetupComponent],
      providers: [
        { provide: AuthService, useValue: authServiceSpy },
        { provide: NotificationService, useValue: notifySpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(TwoFactorSetupComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create and sync current user 2FA status on init', () => {
    expect(component).toBeTruthy();
    expect(authServiceSpy.fetchCurrentUser).toHaveBeenCalledTimes(1);
    expect(component.totpEnabled()).toBeFalse();

    const badge = fixture.debugElement.query(By.css('#totp-status-badge')).nativeElement;
    expect(badge.textContent).toContain('2FA Not Enabled');
  });

  it('should generate QR code data URL and display manual secret key on startSetup', async () => {
    authServiceSpy.setupTotp.and.returnValue(of(mockSetupResponse));

    component.startSetup();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(authServiceSpy.setupTotp).toHaveBeenCalledTimes(1);
    expect(component.setupData()).toEqual(mockSetupResponse);
    expect(component.qrCodeDataUrl()).toMatch(/^data:image\/png;base64,/);

    const qrImg = fixture.debugElement.query(By.css('#totp-qr-image'));
    const secretEl = fixture.debugElement.query(By.css('#totp-secret-key'));
    expect(qrImg).toBeTruthy();
    expect(secretEl.nativeElement.textContent.trim()).toBe('JBSWY3DPEHPK3PXP');
  });

  it('should validate 6-digit numeric code before confirming', async () => {
    authServiceSpy.setupTotp.and.returnValue(of(mockSetupResponse));
    component.startSetup();
    await fixture.whenStable();
    fixture.detectChanges();

    component.confirmForm.setValue({ code: '123' });
    component.onConfirmCode();
    fixture.detectChanges();

    expect(component.codeControl?.invalid).toBeTrue();
    expect(authServiceSpy.confirmTotp).not.toHaveBeenCalled();

    const validationErr = fixture.debugElement.query(By.css('#totp-code-validation-error'));
    expect(validationErr.nativeElement.textContent).toContain('6-digit numeric code');
  });

  it('should confirm valid 6-digit code, enable 2FA, and show success toast', async () => {
    authServiceSpy.setupTotp.and.returnValue(of(mockSetupResponse));
    const enabledUser: User = { ...mockAdmin, totpEnabled: true };
    authServiceSpy.confirmTotp.and.callFake(() => {
      currentUserSignal.set(enabledUser);
      return of(enabledUser);
    });

    component.startSetup();
    await fixture.whenStable();
    fixture.detectChanges();

    component.confirmForm.setValue({ code: '123456' });
    component.onConfirmCode();
    fixture.detectChanges();

    expect(authServiceSpy.confirmTotp).toHaveBeenCalledWith('123456');
    expect(component.totpEnabled()).toBeTrue();
    expect(component.setupData()).toBeNull();
    expect(notifySpy.success).toHaveBeenCalledWith(jasmine.stringContaining('Two-Factor Authentication'));

    const badge = fixture.debugElement.query(By.css('#totp-status-badge')).nativeElement;
    expect(badge.textContent).toContain('2FA Enabled');
  });

  it('should show inline error when confirmTotp returns 401 INVALID_TOTP_CODE', async () => {
    authServiceSpy.setupTotp.and.returnValue(of(mockSetupResponse));
    authServiceSpy.confirmTotp.and.returnValue(
      throwError(() => new HttpErrorResponse({
        status: 401,
        statusText: 'Unauthorized',
        error: { code: 'INVALID_TOTP_CODE', message: 'Invalid TOTP code' }
      }))
    );

    component.startSetup();
    await fixture.whenStable();
    fixture.detectChanges();

    component.confirmForm.setValue({ code: '654321' });
    component.onConfirmCode();
    fixture.detectChanges();

    expect(component.isConfirming()).toBeFalse();
    expect(component.confirmError()).toContain('Invalid 6-digit code');

    const errorAlert = fixture.debugElement.query(By.css('#totp-confirm-error'));
    expect(errorAlert).toBeTruthy();
  });

  it('should reset setup state when cancelSetup is called', async () => {
    authServiceSpy.setupTotp.and.returnValue(of(mockSetupResponse));
    component.startSetup();
    await fixture.whenStable();

    component.cancelSetup();
    expect(component.setupData()).toBeNull();
    expect(component.qrCodeDataUrl()).toBeNull();
  });
});
