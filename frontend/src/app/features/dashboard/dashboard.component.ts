import { CommonModule, DatePipe, isPlatformBrowser } from '@angular/common';
import { Component, OnInit, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';
import { AllocationOverview, MyAllocation } from '../../core/models/allocation.model';
import { AnalyticsSummary } from '../../core/models/analytics.model';
import { ProficiencyLevel, Profile } from '../../core/models/profile.model';
import { Project, ProjectStatus } from '../../core/models/project.model';
import { Role } from '../../core/models/user.model';
import { AllocationService } from '../../core/services/allocation.service';
import { AnalyticsService } from '../../core/services/analytics.service';
import { AuthService } from '../../core/services/auth.service';
import { ProfileService } from '../../core/services/profile.service';
import { ProjectService } from '../../core/services/project.service';
import { NAVIGATION_ITEMS, NavItem } from '../../shared/models/navigation.model';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink, DatePipe],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly profileService = inject(ProfileService);
  private readonly allocationService = inject(AllocationService);
  private readonly projectService = inject(ProjectService);
  private readonly analyticsService = inject(AnalyticsService);
  private readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));

  readonly currentUser = this.authService.currentUser;
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);

  readonly myProfile = signal<Profile | null>(null);
  readonly myAllocations = signal<MyAllocation[]>([]);
  readonly allProfiles = signal<Profile[]>([]);
  readonly projects = signal<Project[]>([]);
  readonly allAllocations = signal<AllocationOverview[]>([]);
  readonly analyticsSummary = signal<AnalyticsSummary | null>(null);

  readonly userRole = computed(() => this.currentUser()?.role ?? Role.EMPLOYEE);

  readonly canViewAnalytics = computed(() => {
    const r = this.userRole();
    return r === Role.ADMIN || r === Role.PROJECT_MANAGER;
  });

  readonly canViewProjects = computed(() => {
    const r = this.userRole();
    return r === Role.ADMIN || r === Role.PROJECT_MANAGER || r === Role.RESOURCE_MANAGER;
  });

  readonly canViewWorkforce = computed(() => {
    const r = this.userRole();
    return (
      r === Role.ADMIN ||
      r === Role.PROJECT_MANAGER ||
      r === Role.RESOURCE_MANAGER ||
      r === Role.HR
    );
  });

  readonly canViewAllAllocations = computed(() => {
    const r = this.userRole();
    return r === Role.ADMIN || r === Role.PROJECT_MANAGER || r === Role.RESOURCE_MANAGER;
  });

  readonly formattedRole = computed(() =>
    this.userRole()
      .split('_')
      .map((word) => word.charAt(0) + word.slice(1).toLowerCase())
      .join(' ')
  );

  readonly todayDate = new Date();

  // ── Personal Metrics ───────────────────────────────────────────────────────

  readonly currentMyAllocations = computed(() => {
    const today = this.todayIsoDate();
    return this.myAllocations().filter((item) => {
      if (item.projectStatus === 'COMPLETED' || item.projectStatus === 'CANCELLED') {
        return false;
      }
      return !item.endDate || item.endDate >= today;
    });
  });

  readonly myAllocationPercent = computed(() =>
    this.currentMyAllocations().reduce((sum, item) => sum + item.allocationPercentage, 0)
  );

  readonly myAvailableCapacity = computed(() => Math.max(0, 100 - this.myAllocationPercent()));

  readonly myHasResume = computed(() => {
    const url = this.myProfile()?.resumeUrl;
    return typeof url === 'string' && url.trim().length > 0;
  });

  // ── Workforce Metrics ──────────────────────────────────────────────────────

  readonly benchProfiles = computed(() =>
    this.allProfiles().filter((p) => (p.capacityPercentage ?? 0) >= 100)
  );

  readonly partialProfiles = computed(() =>
    this.allProfiles().filter((p) => {
      const cap = p.capacityPercentage ?? 0;
      return cap > 0 && cap < 100;
    })
  );

  readonly availableTalent = computed(() =>
    [...this.allProfiles()]
      .filter((p) => (p.capacityPercentage ?? 0) >= 50)
      .sort((a, b) => (b.capacityPercentage ?? 0) - (a.capacityPercentage ?? 0))
      .slice(0, 6)
  );

  readonly workforceUtilizationPercent = computed(() => {
    const analyticsRate = this.analyticsSummary()?.utilization.utilizationRate;
    if (analyticsRate !== undefined && analyticsRate !== null) {
      return Math.round(analyticsRate);
    }
    const list = this.allProfiles();
    if (list.length === 0) return 0;
    const totalAllocated = list.reduce((sum, p) => sum + Math.max(0, 100 - (p.capacityPercentage ?? 100)), 0);
    return Math.round(totalAllocated / list.length);
  });

  readonly resumeReadyCount = computed(() =>
    this.allProfiles().filter((p) => typeof p.resumeUrl === 'string' && p.resumeUrl.trim().length > 0).length
  );

  readonly activeProjects = computed(() =>
    this.projects().filter((p) => p.status === 'ACTIVE')
  );

  readonly plannedProjectsCount = computed(() =>
    this.projects().filter((p) => p.status === 'PLANNED').length
  );

  readonly openPositionsCount = computed(() =>
    this.activeProjects().reduce((sum, p) => sum + (p.positions?.length ?? 0), 0)
  );

  readonly activeAllocationsCount = computed(() => {
    const today = this.todayIsoDate();
    return this.allAllocations().filter((a) => {
      if (a.projectStatus === 'COMPLETED' || a.projectStatus === 'CANCELLED') {
        return false;
      }
      return !a.endDate || a.endDate >= today;
    }).length;
  });

  readonly topDemandedSkills = computed(() => this.analyticsSummary()?.topDemandedSkills ?? []);

  readonly maxSkillDemand = computed(() => {
    const skills = this.topDemandedSkills();
    return skills.reduce((max, s) => Math.max(max, s.demandCount), 1);
  });

  readonly departmentBreakdown = computed(() => {
    const counts = new Map<string, { department: string; count: number; availableCount: number }>();
    for (const p of this.allProfiles()) {
      const dept = p.department?.trim() || 'Unassigned';
      const entry = counts.get(dept) ?? { department: dept, count: 0, availableCount: 0 };
      entry.count++;
      if ((p.capacityPercentage ?? 0) >= 50) {
        entry.availableCount++;
      }
      counts.set(dept, entry);
    }
    return Array.from(counts.values()).sort((a, b) => b.count - a.count);
  });

  readonly quickShortcuts = computed<NavItem[]>(() => {
    const role = this.userRole();
    return NAVIGATION_ITEMS.filter(
      (item) => item.route !== '/dashboard' && item.route !== '/settings' && item.roles.includes(role)
    ).slice(0, 6);
  });

  ngOnInit(): void {
    if (!this.isBrowser) {
      this.isLoading.set(false);
      return;
    }
    this.loadDashboard();
  }

  loadDashboard(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    let failedRequired = false;

    forkJoin({
      myProfile: this.profileService.getMyProfile().pipe(catchError(() => of(null))),
      myAllocations: this.allocationService.getMyAllocations().pipe(
        catchError(() => {
          failedRequired = true;
          return of([] as MyAllocation[]);
        })
      ),
      allProfiles: this.canViewWorkforce()
        ? this.profileService.getAllProfiles().pipe(
            catchError(() => {
              failedRequired = true;
              return of([] as Profile[]);
            })
          )
        : of([] as Profile[]),
      projects: this.canViewProjects()
        ? this.projectService.getProjects().pipe(
            catchError(() => {
              failedRequired = true;
              return of([] as Project[]);
            })
          )
        : of([] as Project[]),
      allAllocations: this.canViewAllAllocations()
        ? this.allocationService.getAllAllocations().pipe(catchError(() => of([] as AllocationOverview[])))
        : of([] as AllocationOverview[]),
      analytics: this.canViewAnalytics()
        ? this.analyticsService.getSummary().pipe(catchError(() => of(null)))
        : of(null)
    }).subscribe({
      next: (result) => {
        this.myProfile.set(result.myProfile);
        this.myAllocations.set(result.myAllocations);
        this.allProfiles.set(result.allProfiles);
        this.projects.set(result.projects);
        this.allAllocations.set(result.allAllocations);
        this.analyticsSummary.set(result.analytics);
        this.isLoading.set(false);
        if (failedRequired) {
          this.errorMessage.set('Some dashboard metrics could not be loaded. You can retry or refresh.');
        }
      },
      error: () => {
        this.isLoading.set(false);
        this.errorMessage.set('Failed to load dashboard data. Please try again.');
      }
    });
  }

  getInitials(firstName?: string | null, lastName?: string | null): string {
    const first = firstName?.charAt(0) ?? '';
    const last = lastName?.charAt(0) ?? '';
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

  getProficiencyBadgeClass(level: ProficiencyLevel): string {
    switch (level) {
      case 'EXPERT':
        return 'bg-emerald-50 text-emerald-700 border-emerald-200';
      case 'ADVANCED':
        return 'bg-blue-50 text-blue-700 border-blue-200';
      case 'INTERMEDIATE':
        return 'bg-teal-50 text-teal-700 border-teal-200';
      case 'BEGINNER':
        return 'bg-amber-50 text-amber-700 border-amber-200';
    }
  }

  getCapacityBadgeClass(capacity: number | null | undefined): string {
    const value = capacity ?? 0;
    if (value >= 80) return 'bg-emerald-50 text-emerald-700 border-emerald-200';
    if (value >= 40) return 'bg-blue-50 text-blue-700 border-blue-200';
    if (value > 0) return 'bg-amber-50 text-amber-700 border-amber-200';
    return 'bg-slate-100 text-slate-600 border-slate-200';
  }

  formatStatus(status: ProjectStatus): string {
    return status.replace('_', ' ');
  }

  private todayIsoDate(): string {
    const now = new Date();
    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
