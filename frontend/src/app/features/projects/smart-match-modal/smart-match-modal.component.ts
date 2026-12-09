import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { extractErrorMessage, isGloballyHandledError } from '../../../core/http/http-error.util';
import { AllocationResponse } from '../../../core/models/allocation.model';
import { EngineerMatch, Project, ProjectPosition } from '../../../core/models/project.model';
import { AllocationService } from '../../../core/services/allocation.service';
import { NotificationService } from '../../../core/services/notification.service';
import { ProjectService } from '../../../core/services/project.service';

@Component({
  selector: 'app-smart-match-modal',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './smart-match-modal.component.html',
  styleUrl: './smart-match-modal.component.scss'
})
export class SmartMatchModalComponent implements OnInit {
  private readonly projectService = inject(ProjectService);
  private readonly allocationService = inject(AllocationService);
  private readonly notify = inject(NotificationService);

  readonly project = input.required<Project>();
  readonly position = input.required<ProjectPosition>();

  readonly closed = output<void>();
  readonly allocated = output<AllocationResponse>();

  readonly matches = signal<EngineerMatch[]>([]);
  readonly isLoading = signal(true);
  readonly loadError = signal<string | null>(null);
  readonly actionError = signal<string | null>(null);

  readonly startDate = signal('');
  readonly endDate = signal('');
  readonly allocatingUserId = signal<number | null>(null);
  readonly allocatedUserIds = signal<Set<number>>(new Set());

  /** Per-engineer allocation percentage editable before clicking "Allocate". */
  readonly allocationPercentages = signal<Record<number, number>>({});

  ngOnInit(): void {
    this.startDate.set(this.todayIsoDate());
    this.endDate.set(this.project().endDate ?? '');
    this.loadMatches();
  }

  loadMatches(): void {
    this.isLoading.set(true);
    this.loadError.set(null);
    this.actionError.set(null);

    this.projectService.getPositionMatches(this.position().id).subscribe({
      next: (data) => {
        this.matches.set(data);
        const defaults: Record<number, number> = {};
        for (const match of data) {
          defaults[match.userId] = Math.min(100, Math.max(1, match.availableCapacityPercentage));
        }
        this.allocationPercentages.set(defaults);
        this.isLoading.set(false);
      },
      error: (error: unknown) => {
        this.isLoading.set(false);
        this.loadError.set(
          extractErrorMessage(error, 'Failed to load recommended engineers. Please try again.')
        );
      }
    });
  }

  getAllocationPercentage(userId: number): number {
    return this.allocationPercentages()[userId] ?? 100;
  }

  setAllocationPercentage(userId: number, value: number | string): void {
    const parsed = Number(value);
    const clamped = Number.isFinite(parsed) ? Math.min(100, Math.max(1, Math.round(parsed))) : 1;
    this.allocationPercentages.update((current) => ({ ...current, [userId]: clamped }));
  }

  isAllocated(userId: number): boolean {
    return this.allocatedUserIds().has(userId);
  }

  onAllocate(match: EngineerMatch): void {
    if (this.allocatingUserId() !== null || this.isAllocated(match.userId)) {
      return;
    }

    const start = this.startDate().trim();
    const end = this.endDate().trim();
    if (start && end && end < start) {
      this.actionError.set('End date cannot be earlier than start date.');
      return;
    }

    const percentage = this.getAllocationPercentage(match.userId);
    if (percentage < 1 || percentage > 100) {
      this.actionError.set('Allocation percentage must be between 1% and 100%.');
      return;
    }

    if (percentage > match.availableCapacityPercentage) {
      this.actionError.set(
        `Cannot allocate ${percentage}% — ${match.firstName} ${match.lastName} only has ${match.availableCapacityPercentage}% capacity available.`
      );
      return;
    }

    this.allocatingUserId.set(match.userId);
    this.actionError.set(null);

    this.allocationService.createAllocation({
      employeeId: match.userId,
      positionId: this.position().id,
      allocationPercentage: percentage,
      startDate: start || null,
      endDate: end || null
    }).subscribe({
      next: (response) => {
        this.allocatingUserId.set(null);
        this.allocatedUserIds.update((set) => {
          const next = new Set(set);
          next.add(match.userId);
          return next;
        });
        this.matches.update((list) =>
          list.map((item) =>
            item.userId === match.userId
              ? { ...item, availableCapacityPercentage: response.remainingCapacityPercentage }
              : item
          )
        );
        this.notify.success(
          `Allocated ${match.firstName} ${match.lastName} (${percentage}%) to ${this.position().title}.`
        );
        this.allocated.emit(response);
      },
      error: (error: unknown) => {
        this.allocatingUserId.set(null);
        if (!isGloballyHandledError(error)) {
          this.actionError.set(
            extractErrorMessage(error, `Failed to allocate ${match.firstName} ${match.lastName}. Please try again.`)
          );
        } else {
          this.actionError.set(`Failed to allocate ${match.firstName} ${match.lastName}. Please try again.`);
        }
      }
    });
  }

  onClose(): void {
    if (this.allocatingUserId() !== null) {
      return;
    }
    this.closed.emit();
  }

  getRankBadgeClass(rank: number): string {
    if (rank === 1) return 'bg-amber-100 text-amber-800 border-amber-300';
    if (rank === 2) return 'bg-slate-200 text-slate-800 border-slate-300';
    if (rank === 3) return 'bg-orange-100 text-orange-800 border-orange-300';
    return 'bg-slate-100 text-slate-600 border-slate-200';
  }

  getScoreBadgeClass(score: number): string {
    if (score >= 75) return 'bg-emerald-50 text-emerald-700 border-emerald-200';
    if (score >= 50) return 'bg-blue-50 text-blue-700 border-blue-200';
    return 'bg-amber-50 text-amber-700 border-amber-200';
  }

  getInitials(match: EngineerMatch): string {
    const first = match.firstName?.charAt(0) ?? '';
    const last = match.lastName?.charAt(0) ?? '';
    return `${first}${last}`.toUpperCase() || '?';
  }

  private todayIsoDate(): string {
    return new Date().toISOString().slice(0, 10);
  }
}
