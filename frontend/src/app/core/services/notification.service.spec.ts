import { TestBed } from '@angular/core/testing';
import { MatSnackBar } from '@angular/material/snack-bar';

import { NotificationService } from './notification.service';

describe('NotificationService', () => {
  let service: NotificationService;
  let snackBarSpy: jasmine.SpyObj<MatSnackBar>;

  beforeEach(() => {
    snackBarSpy = jasmine.createSpyObj('MatSnackBar', ['open', 'dismiss']);

    TestBed.configureTestingModule({
      providers: [
        NotificationService,
        { provide: MatSnackBar, useValue: snackBarSpy }
      ]
    });

    service = TestBed.inject(NotificationService);
  });

  it('should open snackbar with success styling and polite politeness', () => {
    service.success('Saved successfully');

    expect(snackBarSpy.open).toHaveBeenCalledWith(
      'Saved successfully',
      'Close',
      jasmine.objectContaining({
        duration: 4000,
        horizontalPosition: 'right',
        verticalPosition: 'top',
        panelClass: ['sf-toast', 'sf-toast-success'],
        politeness: 'polite'
      })
    );
  });

  it('should open snackbar with error styling and assertive politeness', () => {
    service.error('Server error');

    expect(snackBarSpy.open).toHaveBeenCalledWith(
      'Server error',
      'Close',
      jasmine.objectContaining({
        duration: 7000,
        panelClass: ['sf-toast', 'sf-toast-error'],
        politeness: 'assertive'
      })
    );
  });

  it('should support warning and info variants with custom duration', () => {
    service.warning('Careful', 2500);
    expect(snackBarSpy.open).toHaveBeenCalledWith(
      'Careful',
      'Close',
      jasmine.objectContaining({
        duration: 2500,
        panelClass: ['sf-toast', 'sf-toast-warning']
      })
    );

    service.info('FYI');
    expect(snackBarSpy.open).toHaveBeenCalledWith(
      'FYI',
      'Close',
      jasmine.objectContaining({
        duration: 4000,
        panelClass: ['sf-toast', 'sf-toast-info']
      })
    );
  });

  it('should collapse duplicate messages within the duplicate window', () => {
    service.error('Duplicate failure');
    service.error('Duplicate failure');

    expect(snackBarSpy.open).toHaveBeenCalledTimes(1);
  });

  it('should ignore empty messages', () => {
    service.success('');
    expect(snackBarSpy.open).not.toHaveBeenCalled();
  });

  it('should forward dismiss to MatSnackBar', () => {
    service.dismiss();
    expect(snackBarSpy.dismiss).toHaveBeenCalledTimes(1);
  });
});
