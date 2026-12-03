import { Injectable, inject } from '@angular/core';
import { MatSnackBar, MatSnackBarConfig } from '@angular/material/snack-bar';

export type NotificationType = 'success' | 'error' | 'warning' | 'info';

const DEFAULT_DURATION_MS: Record<NotificationType, number> = {
  success: 4000,
  info: 4000,
  warning: 6000,
  error: 7000
};

/** Identical messages shown within this window are collapsed into a single toast. */
const DUPLICATE_WINDOW_MS = 1500;

/**
 * Global toast / snackbar notifications.
 *
 * Usage:
 * ```ts
 * private readonly notify = inject(NotificationService);
 * this.notify.success('Skill saved.');
 * this.notify.error('Something went wrong.');
 * ```
 */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly snackBar = inject(MatSnackBar);

  private lastMessage: string | null = null;
  private lastShownAt = 0;

  success(message: string, durationMs?: number): void {
    this.show('success', message, durationMs);
  }

  error(message: string, durationMs?: number): void {
    this.show('error', message, durationMs);
  }

  warning(message: string, durationMs?: number): void {
    this.show('warning', message, durationMs);
  }

  info(message: string, durationMs?: number): void {
    this.show('info', message, durationMs);
  }

  dismiss(): void {
    this.snackBar.dismiss();
  }

  show(type: NotificationType, message: string, durationMs?: number): void {
    if (!message) {
      return;
    }

    const now = Date.now();
    if (message === this.lastMessage && now - this.lastShownAt < DUPLICATE_WINDOW_MS) {
      return;
    }
    this.lastMessage = message;
    this.lastShownAt = now;

    const config: MatSnackBarConfig = {
      duration: durationMs ?? DEFAULT_DURATION_MS[type],
      horizontalPosition: 'right',
      verticalPosition: 'top',
      panelClass: ['sf-toast', `sf-toast-${type}`],
      politeness: type === 'error' ? 'assertive' : 'polite'
    };

    this.snackBar.open(message, 'Close', config);
  }
}
