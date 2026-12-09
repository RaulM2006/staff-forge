import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import {
  AbstractControl,
  FormArray,
  FormBuilder,
  FormGroup,
  FormsModule,
  ReactiveFormsModule,
  ValidationErrors,
  Validators
} from '@angular/forms';
import { forkJoin, map, of, switchMap } from 'rxjs';
import { extractErrorMessage } from '../../core/http/http-error.util';
import { NotificationService } from '../../core/services/notification.service';
import { ProjectService } from '../../core/services/project.service';
import {
  CreateProjectPositionRequest,
  CreateProjectRequest,
  Project,
  ProjectPosition,
  ProjectStatus,
  SeniorityLevel
} from '../../core/models/project.model';
import { SmartMatchModalComponent } from './smart-match-modal/smart-match-modal.component';

export type ProjectStatusFilter = ProjectStatus | 'ALL';

function dateRangeValidator(control: AbstractControl): ValidationErrors | null {
  const start = control.get('startDate')?.value as string | null;
  const end = control.get('endDate')?.value as string | null;
  if (start && end && end < start) {
    return { dateRangeInvalid: true };
  }
  return null;
}

@Component({
  selector: 'app-projects',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, DatePipe, SmartMatchModalComponent],
  templateUrl: './projects.component.html',
  styleUrl: './projects.component.scss'
})
export class ProjectsComponent implements OnInit {
  private readonly projectService = inject(ProjectService);
  private readonly fb = inject(FormBuilder);
  private readonly notify = inject(NotificationService);

  readonly projects = signal<Project[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly searchQuery = signal('');
  readonly statusFilter = signal<ProjectStatusFilter>('ACTIVE');

  // Create Project Modal State
  readonly isCreateModalOpen = signal(false);
  readonly isSubmitting = signal(false);
  readonly modalErrorMessage = signal<string | null>(null);

  // Add Position Modal State (for existing projects)
  readonly selectedProjectForRole = signal<Project | null>(null);
  readonly isAddingRole = signal(false);
  readonly roleModalErrorMessage = signal<string | null>(null);

  // Smart Match Modal State
  readonly smartMatchTarget = signal<{ project: Project; position: ProjectPosition } | null>(null);

  readonly statusOptions: { value: ProjectStatus; label: string }[] = [
    { value: 'ACTIVE', label: 'Active' },
    { value: 'PLANNED', label: 'Planned' },
    { value: 'ON_HOLD', label: 'On Hold' },
    { value: 'COMPLETED', label: 'Completed' },
    { value: 'CANCELLED', label: 'Cancelled' }
  ];

  readonly statusFilterOptions: { value: ProjectStatusFilter; label: string }[] = [
    { value: 'ACTIVE', label: 'Active' },
    { value: 'ALL', label: 'All' },
    { value: 'PLANNED', label: 'Planned' },
    { value: 'ON_HOLD', label: 'On Hold' },
    { value: 'COMPLETED', label: 'Completed' },
    { value: 'CANCELLED', label: 'Cancelled' }
  ];

  readonly seniorityOptions: { value: SeniorityLevel; label: string }[] = [
    { value: 'JUNIOR', label: 'Junior' },
    { value: 'MID', label: 'Mid' },
    { value: 'SENIOR', label: 'Senior' },
    { value: 'LEAD', label: 'Lead' }
  ];

  readonly createProjectForm = this.fb.group(
    {
      name: ['', [Validators.required, Validators.maxLength(150)]],
      description: [''],
      status: ['ACTIVE' as ProjectStatus, [Validators.required]],
      startDate: ['', [Validators.required]],
      endDate: [''],
      positions: this.fb.array<FormGroup>([])
    },
    { validators: [dateRangeValidator] }
  );

  readonly addRoleForm = this.fb.group({
    title: ['', [Validators.required, Validators.maxLength(100)]],
    seniorityLevel: ['MID' as SeniorityLevel, [Validators.required]],
    description: ['']
  });

  readonly filteredProjects = computed(() => {
    const query = this.searchQuery().trim().toLowerCase();
    const status = this.statusFilter();

    return this.projects().filter((project) => {
      if (status !== 'ALL' && project.status !== status) {
        return false;
      }

      if (!query) {
        return true;
      }

      const matchesProject =
        project.name.toLowerCase().includes(query) ||
        (project.description?.toLowerCase().includes(query) ?? false);

      const matchesRole = (project.positions ?? []).some(
        (pos) =>
          pos.title.toLowerCase().includes(query) ||
          pos.seniorityLevel.toLowerCase().includes(query)
      );

      return matchesProject || matchesRole;
    });
  });

  readonly statusCounts = computed(() => {
    const list = this.projects();
    const counts: Record<ProjectStatusFilter, number> = {
      ALL: list.length,
      ACTIVE: 0,
      PLANNED: 0,
      ON_HOLD: 0,
      COMPLETED: 0,
      CANCELLED: 0
    };
    for (const p of list) {
      counts[p.status] = (counts[p.status] ?? 0) + 1;
    }
    return counts;
  });

  get positionsArray(): FormArray<FormGroup> {
    return this.createProjectForm.get('positions') as FormArray<FormGroup>;
  }

  get nameControl() {
    return this.createProjectForm.get('name');
  }

  get startDateControl() {
    return this.createProjectForm.get('startDate');
  }

  get roleTitleControl() {
    return this.addRoleForm.get('title');
  }

  ngOnInit(): void {
    this.loadProjects();
  }

  loadProjects(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.projectService.getProjects().subscribe({
      next: (data) => {
        this.projects.set(data);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.errorMessage.set('Failed to load projects from server. Please try again.');
      }
    });
  }

  // ── Create Project Modal ─────────────────────────────────────────────────

  openCreateModal(): void {
    this.createProjectForm.reset({
      name: '',
      description: '',
      status: 'ACTIVE',
      startDate: this.todayIsoDate(),
      endDate: ''
    });
    this.positionsArray.clear();
    this.addPositionRow();
    this.modalErrorMessage.set(null);
    this.isCreateModalOpen.set(true);
  }

  closeCreateModal(): void {
    if (this.isSubmitting()) return;
    this.isCreateModalOpen.set(false);
    this.modalErrorMessage.set(null);
  }

  addPositionRow(): void {
    this.positionsArray.push(
      this.fb.group({
        title: ['', [Validators.required, Validators.maxLength(100)]],
        seniorityLevel: ['MID' as SeniorityLevel, [Validators.required]],
        description: ['']
      })
    );
  }

  removePositionRow(index: number): void {
    this.positionsArray.removeAt(index);
  }

  onCreateProject(): void {
    if (this.createProjectForm.invalid) {
      this.createProjectForm.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.modalErrorMessage.set(null);

    const raw = this.createProjectForm.getRawValue();
    const projectPayload: CreateProjectRequest = {
      name: (raw.name ?? '').trim(),
      description: raw.description?.trim() ? raw.description.trim() : null,
      startDate: raw.startDate ?? '',
      endDate: raw.endDate?.trim() ? raw.endDate.trim() : null,
      status: (raw.status as ProjectStatus) ?? 'ACTIVE'
    };

    const positionPayloads: CreateProjectPositionRequest[] = this.positionsArray.controls.map((group) => {
      const val = group.getRawValue();
      return {
        title: (val.title ?? '').trim(),
        seniorityLevel: (val.seniorityLevel as SeniorityLevel) ?? 'MID',
        description: val.description?.trim() ? val.description.trim() : null
      };
    });

    this.projectService
      .createProject(projectPayload)
      .pipe(
        switchMap((createdProject) => {
          if (positionPayloads.length === 0) {
            return of({ ...createdProject, positions: createdProject.positions ?? [] });
          }

          return forkJoin(
            positionPayloads.map((pos) => this.projectService.addPosition(createdProject.id, pos))
          ).pipe(
            map((createdPositions) => ({
              ...createdProject,
              positions: [...(createdProject.positions ?? []), ...createdPositions]
            }))
          );
        })
      )
      .subscribe({
        next: (fullProject) => {
          this.projects.update((current) => [fullProject, ...current]);
          if (this.statusFilter() !== 'ALL' && this.statusFilter() !== fullProject.status) {
            this.statusFilter.set(fullProject.status);
          }
          this.isSubmitting.set(false);
          this.isCreateModalOpen.set(false);
          const roleCount = fullProject.positions.length;
          const roleSuffix = roleCount > 0 ? ` with ${roleCount} required role${roleCount > 1 ? 's' : ''}` : '';
          this.notify.success(`Project "${fullProject.name}" created${roleSuffix}.`);
        },
        error: (error: unknown) => {
          this.isSubmitting.set(false);
          this.modalErrorMessage.set(
            extractErrorMessage(error, 'Failed to create project. Please check your inputs and try again.')
          );
        }
      });
  }

  // ── Add Role Modal (existing project) ────────────────────────────────────

  openAddRoleModal(project: Project): void {
    this.addRoleForm.reset({
      title: '',
      seniorityLevel: 'MID',
      description: ''
    });
    this.roleModalErrorMessage.set(null);
    this.selectedProjectForRole.set(project);
  }

  closeAddRoleModal(): void {
    if (this.isAddingRole()) return;
    this.selectedProjectForRole.set(null);
    this.roleModalErrorMessage.set(null);
  }

  onAddRoleToProject(): void {
    const targetProject = this.selectedProjectForRole();
    if (!targetProject) return;

    if (this.addRoleForm.invalid) {
      this.addRoleForm.markAllAsTouched();
      return;
    }

    this.isAddingRole.set(true);
    this.roleModalErrorMessage.set(null);

    const raw = this.addRoleForm.getRawValue();
    const payload: CreateProjectPositionRequest = {
      title: (raw.title ?? '').trim(),
      seniorityLevel: (raw.seniorityLevel as SeniorityLevel) ?? 'MID',
      description: raw.description?.trim() ? raw.description.trim() : null
    };

    this.projectService.addPosition(targetProject.id, payload).subscribe({
      next: (createdPosition) => {
        this.projects.update((current) =>
          current.map((p) =>
            p.id === targetProject.id
              ? { ...p, positions: [...(p.positions ?? []), createdPosition] }
              : p
          )
        );
        this.isAddingRole.set(false);
        this.selectedProjectForRole.set(null);
        this.notify.success(`Added "${createdPosition.title}" to "${targetProject.name}".`);
      },
      error: (error: unknown) => {
        this.isAddingRole.set(false);
        this.roleModalErrorMessage.set(
          extractErrorMessage(error, 'Failed to add tech role. Please try again.')
        );
      }
    });
  }

  // ── Smart Match Modal ────────────────────────────────────────────────────

  openSmartMatchModal(project: Project, position: ProjectPosition): void {
    this.smartMatchTarget.set({ project, position });
  }

  closeSmartMatchModal(): void {
    this.smartMatchTarget.set(null);
  }

  // ── Display Helpers ──────────────────────────────────────────────────────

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

  formatStatus(status: ProjectStatusFilter): string {
    return status.replace('_', ' ');
  }

  private todayIsoDate(): string {
    return new Date().toISOString().slice(0, 10);
  }
}
