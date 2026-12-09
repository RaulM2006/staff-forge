import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import * as QRCode from 'qrcode';

import { extractErrorMessage, isGloballyHandledError } from '../../../core/http/http-error.util';
import { AuthService, TotpSetupResponse } from '../../../core/services/auth.service';
import { NotificationService } from '../../../core/services/notification.service';

@Component({
  selector: 'app-two-factor-setup',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatIconModule],
  templateUrl: './two-factor-setup.component.html',
  styleUrl: './two-factor-setup.component.scss'
})
export class TwoFactorSetupComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly fb = inject(FormBuilder);
  private readonly notify = inject(NotificationService);

  readonly currentUser = this.authService.currentUser;
  readonly totpEnabled = computed(() => Boolean(this.currentUser()?.totpEnabled));

  readonly isLoadingStatus = signal(false);
  readonly isGenerating = signal(false);
  readonly isConfirming = signal(false);

  readonly setupData = signal<TotpSetupResponse | null>(null);
  readonly qrCodeDataUrl = signal<string | null>(null);
  readonly setupError = signal<string | null>(null);
  readonly confirmError = signal<string | null>(null);
  readonly secretCopied = signal(false);

  readonly confirmForm = this.fb.group({
    code: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]]
  });

  get codeControl() {
    return this.confirmForm.get('code');
  }

  ngOnInit(): void {
    this.syncCurrentUserStatus();
  }

  syncCurrentUserStatus(): void {
    if (!this.authService.getToken()) {
      return;
    }

    this.isLoadingStatus.set(true);
    this.authService.fetchCurrentUser().subscribe({
      next: () => {
        this.isLoadingStatus.set(false);
      },
      error: () => {
        this.isLoadingStatus.set(false);
      }
    });
  }

  startSetup(): void {
    this.isGenerating.set(true);
    this.setupError.set(null);
    this.confirmError.set(null);
    this.confirmForm.reset();

    this.authService.setupTotp().subscribe({
      next: async (response) => {
        try {
          const dataUrl = await this.generateQrCodeDataUrl(response.qrCodeUri);
          this.setupData.set(response);
          this.qrCodeDataUrl.set(dataUrl);
          this.isGenerating.set(false);
        } catch {
          this.isGenerating.set(false);
          this.setupError.set('Failed to render the QR code. Please try again.');
        }
      },
      error: (error: unknown) => {
        this.isGenerating.set(false);
        if (!isGloballyHandledError(error)) {
          this.setupError.set(
            extractErrorMessage(error, 'Unable to start 2FA setup. Please try again.')
          );
        } else {
          this.setupError.set('Unable to start 2FA setup. Please try again.');
        }
      }
    });
  }

  cancelSetup(): void {
    if (this.isConfirming()) {
      return;
    }
    this.setupData.set(null);
    this.qrCodeDataUrl.set(null);
    this.confirmError.set(null);
    this.confirmForm.reset();
  }

  onConfirmCode(): void {
    if (this.confirmForm.invalid) {
      this.confirmForm.markAllAsTouched();
      return;
    }

    const rawCode = (this.confirmForm.getRawValue().code ?? '').trim();
    this.isConfirming.set(true);
    this.confirmError.set(null);

    this.authService.confirmTotp(rawCode).subscribe({
      next: () => {
        this.isConfirming.set(false);
        this.setupData.set(null);
        this.qrCodeDataUrl.set(null);
        this.confirmForm.reset();
        this.notify.success('Two-Factor Authentication has been enabled for your account.');
      },
      error: (error: unknown) => {
        this.isConfirming.set(false);

        if (error instanceof HttpErrorResponse && error.status === 401 && error.error?.code === 'INVALID_TOTP_CODE') {
          this.confirmError.set('Invalid 6-digit code. Please check Google Authenticator and try again.');
          return;
        }

        this.confirmError.set(
          extractErrorMessage(error, 'Failed to verify the authentication code. Please try again.')
        );
      }
    });
  }

  onCodeInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const digitsOnly = input.value.replace(/\D/g, '').slice(0, 6);
    if (input.value !== digitsOnly) {
      input.value = digitsOnly;
      this.codeControl?.setValue(digitsOnly);
    }
  }

  async copySecret(): Promise<void> {
    const secret = this.setupData()?.secret;
    if (!secret || typeof navigator === 'undefined' || !navigator.clipboard) {
      return;
    }

    try {
      await navigator.clipboard.writeText(secret);
      this.secretCopied.set(true);
      this.notify.info('Setup key copied to clipboard.');
      setTimeout(() => this.secretCopied.set(false), 2500);
    } catch {
      this.notify.warning('Could not copy automatically. Please select and copy the key manually.');
    }
  }

  protected generateQrCodeDataUrl(uri: string): Promise<string> {
    return QRCode.toDataURL(uri, {
      width: 220,
      margin: 2,
      color: {
        dark: '#0f172a',
        light: '#ffffff'
      }
    });
  }
}
