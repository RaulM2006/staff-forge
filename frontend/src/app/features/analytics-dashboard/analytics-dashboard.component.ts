import { isPlatformBrowser } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnInit, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  ArcElement,
  BarController,
  BarElement,
  CategoryScale,
  Chart,
  ChartData,
  ChartOptions,
  LinearScale,
  PieController,
  Tooltip
} from 'chart.js';
import { BaseChartDirective } from 'ng2-charts';
import { AnalyticsSummary } from '../../core/models/analytics.model';
import { AnalyticsService } from '../../core/services/analytics.service';

// Register only what the two charts need. This module lives in a lazy-loaded chunk,
// so Chart.js stays out of the initial bundle.
Chart.register(ArcElement, BarController, BarElement, CategoryScale, LinearScale, PieController, Tooltip);

interface ChartPalette {
  allocated: string;
  bench: string;
  skills: string;
  text: string;
  grid: string;
}

/** Used when a CSS variable is missing (and during tests). Values match tailwind.config.js tokens. */
const FALLBACK_PALETTE: ChartPalette = {
  allocated: '#1E40AF',
  bench: '#D97706',
  skills: '#1E40AF',
  text: '#64748B',
  grid: '#E2E8F0'
};

@Component({
  selector: 'app-analytics-dashboard',
  standalone: true,
  imports: [BaseChartDirective],
  templateUrl: './analytics-dashboard.component.html',
  styleUrl: './analytics-dashboard.component.scss'
})
export class AnalyticsDashboardComponent implements OnInit {
  private readonly analyticsService = inject(AnalyticsService);
  private readonly destroyRef = inject(DestroyRef);

  /** Charts need a canvas, and the data is only fetched in the browser (SSR / prerender safe). */
  readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));

  readonly summary = signal<AnalyticsSummary | null>(null);
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly palette = signal<ChartPalette>(FALLBACK_PALETTE);

  readonly totalEngineers = computed(() => this.summary()?.bench.totalEngineers ?? 0);
  readonly allocatedCount = computed(() => this.summary()?.utilization.allocatedEngineers ?? 0);
  readonly benchCount = computed(() => this.summary()?.bench.benchCount ?? 0);
  readonly allocatedShare = computed(() => this.share(this.allocatedCount()));
  readonly benchShare = computed(() => this.share(this.benchCount()));
  readonly topSkills = computed(() => this.summary()?.topDemandedSkills ?? []);

  // ── Pie: Allocated vs. Bench ───────────────────────────────────────────────

  readonly pieData = computed<ChartData<'pie', number[], string>>(() => {
    const colors = this.palette();
    return {
      labels: ['Allocated', 'Bench'],
      datasets: [
        {
          data: [this.allocatedCount(), this.benchCount()],
          backgroundColor: [colors.allocated, colors.bench],
          borderColor: '#FFFFFF',
          borderWidth: 2
        }
      ]
    };
  });

  readonly pieOptions: ChartOptions<'pie'> = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      tooltip: {
        callbacks: {
          label: (ctx) => {
            const value = Number(ctx.raw);
            return ` ${ctx.label}: ${value} (${this.share(value)}%)`;
          }
        }
      }
    }
  };

  readonly pieAriaLabel = computed(
    () =>
      `Pie chart: ${this.allocatedCount()} of ${this.totalEngineers()} engineers allocated ` +
      `(${this.allocatedShare()}%), ${this.benchCount()} on bench (${this.benchShare()}%).`
  );

  // ── Bar: Top Demanded Skills ───────────────────────────────────────────────

  readonly barData = computed<ChartData<'bar', number[], string>>(() => {
    const colors = this.palette();
    const skills = this.topSkills();
    return {
      labels: skills.map((skill) => skill.skillName),
      datasets: [
        {
          label: 'Active allocations',
          data: skills.map((skill) => skill.demandCount),
          backgroundColor: colors.skills,
          borderRadius: 4,
          maxBarThickness: 28
        }
      ]
    };
  });

  readonly barOptions = computed<ChartOptions<'bar'>>(() => {
    const colors = this.palette();
    const skills = this.topSkills();
    return {
      indexAxis: 'y',
      responsive: true,
      maintainAspectRatio: false,
      plugins: {
        tooltip: {
          callbacks: {
            label: (ctx) => {
              const count = Number(ctx.raw);
              return ` ${count} active allocation${count === 1 ? '' : 's'}`;
            },
            afterLabel: (ctx) => skills[ctx.dataIndex]?.category ?? ''
          }
        }
      },
      scales: {
        x: {
          beginAtZero: true,
          ticks: { precision: 0, color: colors.text },
          grid: { color: colors.grid }
        },
        y: {
          ticks: { color: colors.text },
          grid: { display: false }
        }
      }
    };
  });

  readonly barAriaLabel = computed(() => {
    const skills = this.topSkills();
    if (skills.length === 0) {
      return 'Bar chart: no skills in use.';
    }
    return (
      'Bar chart of skills by active allocations: ' +
      skills.map((skill) => `${skill.skillName} ${skill.demandCount}`).join(', ') +
      '.'
    );
  });

  ngOnInit(): void {
    if (!this.isBrowser) {
      return;
    }
    this.palette.set(this.resolvePalette());
    this.load();
  }

  load(): void {
    if (!this.isBrowser) {
      return;
    }

    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.analyticsService
      .getSummary()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (summary) => {
          this.summary.set(summary);
          this.isLoading.set(false);
        },
        error: (error: unknown) => {
          this.isLoading.set(false);
          this.errorMessage.set(
            error instanceof HttpErrorResponse && error.status === 403
              ? 'You do not have permission to view analytics.'
              : 'Failed to load analytics from server. Please try again.'
          );
        }
      });
  }

  private share(value: number): number {
    const total = this.totalEngineers();
    return total > 0 ? Math.round((value * 100) / total) : 0;
  }

  /** Chart.js draws on a canvas and cannot resolve var(--…), so read the theme tokens once. */
  private resolvePalette(): ChartPalette {
    const style = getComputedStyle(document.documentElement);
    const read = (name: string, fallback: string) => style.getPropertyValue(name).trim() || fallback;

    return {
      allocated: read('--sf-color-primary', FALLBACK_PALETTE.allocated),
      bench: read('--sf-color-warning', FALLBACK_PALETTE.bench),
      skills: read('--sf-color-primary', FALLBACK_PALETTE.skills),
      text: read('--sf-color-text-muted', FALLBACK_PALETTE.text),
      grid: read('--sf-color-border', FALLBACK_PALETTE.grid)
    };
  }
}