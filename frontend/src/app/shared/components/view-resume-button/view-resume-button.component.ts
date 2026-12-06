import { Component, EventEmitter, Input, Output, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ProfileService } from '../../../core/services/profile.service';

@Component({
  selector: 'app-view-resume-button',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './view-resume-button.component.html',
})
export class ViewResumeButtonComponent {
  private readonly profileService = inject(ProfileService);

  /** Target engineer's User ID (e.g., EngineerMatchResponseDto.userId). */
  @Input({ required: true }) userId!: number;

  /** Optional flag if the parent already knows whether a resume exists. */
  @Input() hasResume = true;

  /** Button label. */
  @Input() label = 'View Resume';

  /** Visual size variant. */
  @Input() size: 'sm' | 'md' = 'sm';

  /** Emits a human-readable message if fetching/opening the resume fails. */
  @Output() resumeError = new EventEmitter<string>();

  readonly isLoading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  onViewResume(): void {
    if (this.isLoading() || !this.hasResume || !this.userId) {
      return;
    }

    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.profileService.getEmployeeResume(this.userId).subscribe({
      next: (blob) => {
        this.isLoading.set(false);
        const opened = this.profileService.openResumeBlob(blob);
        if (!opened) {
          const msg = 'Pop-up was blocked by your browser. Please allow pop-ups to view the resume.';
          this.errorMessage.set(msg);
          this.resumeError.emit(msg);
        }
      },
      error: (error: unknown) => {
        this.isLoading.set(false);
        const msg = this.resolveErrorMessage(error);
        this.errorMessage.set(msg);
        this.resumeError.emit(msg);
      }
    });
  }

  private resolveErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      if (error.status === 404) {
        return 'No resume uploaded for this engineer.';
      }
      if (error.status === 403) {
        return 'You do not have permission to view this resume.';
      }
    }
    return 'Failed to load resume. Please try again.';
  }
}