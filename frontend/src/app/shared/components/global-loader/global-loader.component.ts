import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';

import { LoadingService } from '../../../core/services/loading.service';

/**
 * Thin indeterminate progress bar pinned to the top of the viewport.
 * Visible while any tracked HTTP request is pending.
 * A short CSS delay prevents flicker for very fast requests.
 */
@Component({
  selector: 'app-global-loader',
  standalone: true,
  imports: [MatProgressBarModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (loadingService.isLoading()) {
      <div class="sf-global-loader" role="progressbar" aria-label="Loading" aria-busy="true">
        <mat-progress-bar mode="indeterminate" />
      </div>
    }
  `,
  styles: [`
    .sf-global-loader {
      position: fixed;
      top: 0;
      left: 0;
      right: 0;
      z-index: 1100;
      pointer-events: none;
      opacity: 0;
      animation: sf-loader-fade-in 150ms ease-out 200ms forwards;
    }

    .sf-global-loader ::ng-deep .mat-mdc-progress-bar {
      --mdc-linear-progress-track-height: 3px;
      --mdc-linear-progress-active-indicator-height: 3px;
      --mdc-linear-progress-active-indicator-color: var(--sf-color-primary, #1E40AF);
      --mdc-linear-progress-track-color: var(--sf-color-primary-100, #dbeafe);
    }

    @keyframes sf-loader-fade-in {
      to { opacity: 1; }
    }
  `]
})
export class GlobalLoaderComponent {
  protected readonly loadingService = inject(LoadingService);
}
