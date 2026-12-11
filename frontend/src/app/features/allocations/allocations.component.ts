import { CommonModule, DatePipe, isPlatformBrowser } from '@angular/common';
import { Component, OnInit, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormsModule,
  ReactiveFormsModule,
  ValidationErrors,
  Validators
} from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { extractErrorMessage, isGloballyHandledError } from '../../core/http/http-error.util';
import { AllocationOverview } from '../../core/models/allocation.model';
import { Profile } from '../../core/models/profile.model';
import { Project, ProjectPosition, ProjectStatus } from '../../core/models/project.model';
import { AllocationService } from '../../core/services/allocation.service';
import { NotificationService } from '../../core/services/notification.service';
import { ProfileService } from '../../core/services/profile.service';
import { ProjectService } from '../../core/services/project.service';

export type AllocationScopeFilter = 'CURRENT' | 'ALL' | 'ENDING_SOON';

function allocationDateRangeValidator(control: AbstractControl): ValidationErrors | null {
  const start = control.get('startDate')?.value as string | null;
  const end = control.get('endDate')?.value as string | null;
  if (start && end && end < start) {
    return { dateRangeInvalid: true };
  }
  return null;
}

@Component({
  selector: 'app-allocations',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, DatePipe],
  templateUrl: './allocations.component.html',
  styleUrl: './allocations.component.scss'
})
export class AllocationsComponent implements OnInit {
  private readonly allocationService = inject(AllocationService);
  private readonly projectService = inject(ProjectService);
  private readonly profileService = inject(ProfileService);
  private readonly fb = inject(FormBuilder);
  private readonly notify = inject(NotificationService);
  private readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));

  readonly allocations = signal<AllocationOverview[]>([]);
  readonly projects = signal<Project[]>([]);
  readonly profiles = signal<Profile[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);

  readonly scopeFilter = signal<AllocationScopeFilter>('CURRENT');
  readonly projectFilter = signal<string>('ALL');
  readonly statusFilter = signal<string>('ALL');
  readonly searchQuery = signal('');

  // Create Allocation Modal
  readonly isCreateModalOpen = signal(false);
  readonly isSubmitting = signal(false);
  readonly modalErrorMessage = signal<string | null>(null);
  readonly selectedProjectId = signal<string>('');

  // Release / Delete Confirmation Modal
  readonly allocationToDelete = signal<AllocationOverview | null>(null);
  readonly isDeleting = signal(false);

  readonly createForm = this.fb.group(
    {
      projectId: ['', [Validators.required]],
      positionId: ['', [Validators.required]],
      employeeId: ['', [Validators.required]],
      allocationPercentage: [50, [Validators.required, Validators.min(1), Validators.max(100)]],
      startDate: [this.todayIsoDate(), [Validators.required]],
      endDate: ['']
    },
    { validators: [allocationDateRangeValidator] }
  );

  readonly scopeOptions: { value: AllocationScopeFilter; label: string }[] = [
    { value: 'CURRENT', label: 'Current' },
    { value: 'ENDING_SOON', label: 'Ending Soon (30d)' },
    { value: 'ALL', label: 'All History' }
  ];

  readonly statusOptions: { value: string; label: string }[] = [
    { value: 'ALL', label: 'All Statuses' },
    { value: 'ACTIVE', label: 'Active' },
    { value: 'PLANNED', label: 'Planned' },
    { value: 'ON_HOLD', label: 'On Hold' },
    { value: 'COMPLETED', label: 'Completed' },
    { value: 'CANCELLED', label: 'Cancelled' }
  ];

  readonly currentAllocations = computed(() =>
    this.allocations().filter((a) => this.isCurrentAllocation(a))
  );

  readonly endingSoonAllocations = computed(() =>
    this.currentAllocations().filter((a) => this.isEndingSoon(a))
  );

  readonly scopeCounts = computed<Record<AllocationScopeFilter, number>>(() => ({
    CURRENT: this.currentAllocations().length,
    ENDING_SOON: this.endingSoonAllocations().length,
    ALL: this.allocations().length
  }));

  readonly uniqueStaffedEngineersCount = computed(() => {
    const ids = new Set(this.currentAllocations().map((a) => a.employeeId));
    return ids.size;
  });

  readonly averageAllocationPercent = computed(() => {
    const list = this.currentAllocations();
    if (list.length === 0) return 0;
    const sum = list.reduce((acc, item) => acc + item.allocationPercentage, 0);
    return Math.round(sum / list.length);
  });

  readonly projectFilterOptions = computed(() => {
    const map = new Map<number, string>();
    for (const a of this.allocations()) {
      if (a.projectId && a.projectName) {
        map.set(a.projectId, a.projectName);
      }
    }
    return Array.from(map.entries())
      .map(([id, name]) => ({ id: String(id), name }))
      .sort((a, b) => a.name.localeCompare(b.name));
  });

  readonly filteredAllocations = computed(() => {
    const scope = this.scopeFilter();
    const projectId = this.projectFilter();
    const status = this.statusFilter();
    const query = this.searchQuery().trim().toLowerCase();

    const base =
      scope === 'CURRENT'
        ? this.currentAllocations()
        : scope === 'ENDING_SOON'
          ? this.endingSoonAllocations()
          : this.allocations();

    return base.filter((item) => {
      if (projectId !== 'ALL' && String(item.projectId) !== projectId) {
        return false;
      }
      if (status !== 'ALL' && item.projectStatus !== status) {
        return false;
      }
      if (!query) return true;

      return (
        item.employeeName.toLowerCase().includes(query) ||
        item.employeeEmail.toLowerCase().includes(query) ||
        (item.jobTitle?.toLowerCase().includes(query) ?? false) ||
        item.projectName.toLowerCase().includes(query) ||
        item.positionTitle.toLowerCase().includes(query) ||
        (item.projectManagerName?.toLowerCase().includes(query) ?? false)
      );
    });
  });

  readonly projectsWithPositions = computed(() =>
    this.projects().filter((p) => (p.positions?.length ?? 0) > 0 && p.status !== 'COMPLETED' && p.status !== 'CANCELLED')
  );

  readonly availablePositionsForSelectedProject = computed<ProjectPosition[]>(() => {
    const pid = Number(this.selectedProjectId());
    if (!pid) return [];
    const proj = this.projects().find((p) => p.id === pid);
    return proj?.positions ?? [];
  });

  readonly availableEmployees = computed(() =>
    [...this.profiles()]
      .filter((p) => (p.capacityPercentage ?? 0) > 0)
      .sort((a, b) => (b.capacityPercentage ?? 0) - (a.capacityPercentage ?? 0))
  );

  readonly hasActiveFilters = computed(
    () =>
      this.scopeFilter() !== 'CURRENT' ||
      this.projectFilter() !== 'ALL' ||
      this.statusFilter() !== 'ALL' ||
      this.searchQuery().trim().length > 0
  );

  ngOnInit(): void {
    if (!this.isBrowser) {
      this.isLoading.set(false);
      return;
    }
    this.loadData();
  }

  loadData(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    forkJoin({
      allocations: this.allocationService.getAllAllocations(),
      projects: this.projectService.getProjects().pipe(catchError(() => of([] as Project[]))),
      profiles: this.profileService.getAllProfiles().pipe(catchError(() => of([] as Profile[])))
    }).subscribe({
      next: ({ allocations, projects, profiles }) => {
        this.allocations.set(allocations);
        this.projects.set(projects);
        this.profiles.set(profiles);
        this.isLoading.set(false);
      },
      error: (error: unknown) => {
        this.isLoading.set(false);
        this.errorMessage.set(
          extractErrorMessage(error, 'Failed to load allocations from server. Please try again.')
        );
      }
    });
  }

  resetFilters(): void {
    this.scopeFilter.set('CURRENT');
    this.projectFilter.set('ALL');
    this.statusFilter.set('ALL');
    this.searchQuery.set('');
  }

  // ── Create Allocation Modal ────────────────────────────────────────────────

  openCreateModal(): void {
    const firstProject = this.projectsWithPositions()[0];
    const defaultProjectId = firstProject ? String(firstProject.id) : '';
    const defaultPositionId = firstProject?.positions[0] ? String(firstProject.positions[0].id) : '';
    const firstEmployee = this.availableEmployees()[0];
    const defaultEmployeeId = firstEmployee ? String(firstEmployee.userId) : '';
    const defaultCapacity = firstEmployee ? Math.min(50, firstEmployee.capacityPercentage ?? 50) : 50;

    this.selectedProjectId.set(defaultProjectId);
    this.createForm.reset({
      projectId: defaultProjectId,
      positionId: defaultPositionId,
      employeeId: defaultEmployeeId,
      allocationPercentage: Math.max(1, defaultCapacity),
      startDate: this.todayIsoDate(),
      endDate: firstProject?.endDate ?? ''
    });
    this.modalErrorMessage.set(null);
    this.isCreateModalOpen.set(true);
  }

  closeCreateModal(): void {
    if (this.isSubmitting()) return;
    this.isCreateModalOpen.set(false);
    this.modalErrorMessage.set(null);
  }

  onProjectSelectionChange(projectId: string): void {
    this.selectedProjectId.set(projectId);
    const proj = this.projects().find((p) => String(p.id) === projectId);
    const firstPos = proj?.positions?.[0];
    this.createForm.patchValue({
      positionId: firstPos ? String(firstPos.id) : '',
      endDate: proj?.endDate ?? ''
    });
  }

  onEmployeeSelectionChange(employeeId: string): void {
    const profile = this.profiles().find((p) => String(p.userId) === employeeId);
    if (!profile) return;
    const cap = profile.capacityPercentage ?? 0;
    const currentPct = Number(this.createForm.get('allocationPercentage')?.value ?? 50);
    if (cap > 0 && currentPct > cap) {
      this.createForm.patchValue({ allocationPercentage: cap });
    }
  }

  onCreateAllocation(): void {
    if (this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }

    const raw = this.createForm.getRawValue();
    const employeeId = Number(raw.employeeId);
    const positionId = Number(raw.positionId);
    const allocationPercentage = Number(raw.allocationPercentage);

    const selectedEmployee = this.profiles().find((p) => p.userId === employeeId);
    if (selectedEmployee && allocationPercentage > (selectedEmployee.capacityPercentage ?? 0)) {
      this.modalErrorMessage.set(
        `Cannot allocate ${allocationPercentage}% — ${selectedEmployee.firstName} ${selectedEmployee.lastName} only has ${selectedEmployee.capacityPercentage ?? 0}% capacity available.`
      );
      return;
    }

    this.isSubmitting.set(true);
    this.modalErrorMessage.set(null);

    this.allocationService
      .createAllocation({
        employeeId,
        positionId,
        allocationPercentage,
        startDate: raw.startDate || null,
        endDate: raw.endDate?.trim() ? raw.endDate.trim() : null
      })
      .subscribe({
        next: (response) => {
          this.isSubmitting.set(false);
          this.isCreateModalOpen.set(false);
          this.notify.success(
            `Allocated ${response.employeeName} (${response.allocationPercentage}%) to ${response.positionTitle}.`
          );
          this.loadData();
        },
        error: (error: unknown) => {
          this.isSubmitting.set(false);
          this.modalErrorMessage.set(
            extractErrorMessage(error, 'Failed to create allocation. Please check your inputs.')
          );
        }
      });
  }

  // ── Release / Delete Allocation ────────────────────────────────────────────

  confirmDelete(allocation: AllocationOverview): void {
    this.allocationToDelete.set(allocation);
  }

  cancelDelete(): void {
    if (this.isDeleting()) return;
    this.allocationToDelete.set(null);
  }

  executeDelete(): void {
    const target = this.allocationToDelete();
    if (!target) return;

    this.isDeleting.set(true);

    this.allocationService.deleteAllocation(target.id).subscribe({
      next: () => {
        this.isDeleting.set(false);
        this.allocationToDelete.set(null);
        this.notify.success(
          `Released ${target.employeeName} from ${target.projectName} (${target.positionTitle}).`
        );
        this.loadData();
      },
      error: (error: unknown) => {
        this.isDeleting.set(false);
        this.allocationToDelete.set(null);
        if (!isGloballyHandledError(error)) {
          this.notify.error(
            extractErrorMessage(error, 'Failed to release allocation. Please try again.')
          );
        }
      }
    });
  }

  // ── Helpers ────────────────────────────────────────────────────────────────

  isCurrentAllocation(allocation: AllocationOverview): boolean {
    if (allocation.projectStatus === 'COMPLETED' || allocation.projectStatus === 'CANCELLED') {
      return false;
    }
    if (!allocation.endDate) return true;
    return allocation.endDate >= this.todayIsoDate();
  }

  isEndingSoon(allocation: AllocationOverview): boolean {
    if (!allocation.endDate || !this.isCurrentAllocation(allocation)) {
      return false;
    }
    const today = this.todayIsoDate();
    const limit = new Date();
    limit.setDate(limit.getDate() + 30);
    const limitIso = this.formatIsoDate(limit);
    return allocation.endDate >= today && allocation.endDate <= limitIso;
  }

  getInitials(name: string): string {
    const parts = name.trim().split(/\s+/);
    const first = parts[0]?.charAt(0) ?? '';
    const last = parts[1]?.charAt(0) ?? '';
    return `${first}${last}`.toUpperCase() || '?';
  }

  getStatusBadgeClass(status: ProjectStatus): string {
    switch (status) {
      case 'ACTIVE':
        return 'bg-emerald-50 text-emerald-700 border-emerald-200';
      case 'PLANNED':
        return 'bg-blue-50 text-blue-700 border-blue-200';
      case 'ON_HOLD':
        return 'bg-amber-50 text-amber-700 border-amber-200';
      case 'COMPLETED':
        return 'bg-slate-100 text-slate-700 border-slate-300';
      case 'CANCELLED':
        return 'bg-red-50 text-red-700 border-red-200';
    }
  }

  formatStatus(status: ProjectStatus): string {
    return status.replace('_', ' ');
  }

  private todayIsoDate(): string {
    return this.formatIsoDate(new Date());
  }

  private formatIsoDate(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
