import { CommonModule, isPlatformBrowser } from '@angular/common';
import { Component, OnInit, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { extractErrorMessage } from '../../core/http/http-error.util';
import { ProficiencyLevel, Profile } from '../../core/models/profile.model';
import { NotificationService } from '../../core/services/notification.service';
import { ProfileService } from '../../core/services/profile.service';
import { ViewResumeButtonComponent } from '../../shared/components/view-resume-button/view-resume-button.component';

export type AvailabilityFilter = 'ALL' | 'BENCH' | 'AVAILABLE' | 'PARTIAL' | 'FULL';

@Component({
  selector: 'app-employees',
  standalone: true,
  imports: [CommonModule, FormsModule, ViewResumeButtonComponent],
  templateUrl: './employees.component.html',
  styleUrl: './employees.component.scss'
})
export class EmployeesComponent implements OnInit {
  private readonly profileService = inject(ProfileService);
  private readonly notify = inject(NotificationService);
  private readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));

  readonly profiles = signal<Profile[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);

  readonly searchQuery = signal('');
  readonly availabilityFilter = signal<AvailabilityFilter>('ALL');
  readonly departmentFilter = signal('ALL');
  readonly seniorityFilter = signal('ALL');

  readonly selectedEmployee = signal<Profile | null>(null);

  readonly availabilityOptions: { value: AvailabilityFilter; label: string }[] = [
    { value: 'ALL', label: 'All' },
    { value: 'BENCH', label: 'On Bench (100%)' },
    { value: 'AVAILABLE', label: 'Available (50%+)' },
    { value: 'PARTIAL', label: 'Partial (1-99%)' },
    { value: 'FULL', label: 'Fully Allocated (0%)' }
  ];

  readonly seniorityOptions = ['ALL', 'JUNIOR', 'MID', 'SENIOR', 'LEAD'];

  readonly departments = computed(() => {
    const set = new Set<string>();
    for (const p of this.profiles()) {
      if (p.department?.trim()) {
        set.add(p.department.trim());
      }
    }
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  });

  readonly benchCount = computed(
    () => this.profiles().filter((p) => (p.capacityPercentage ?? 0) >= 100).length
  );

  readonly partialCount = computed(
    () =>
      this.profiles().filter((p) => {
        const cap = p.capacityPercentage ?? 0;
        return cap > 0 && cap < 100;
      }).length
  );

  readonly resumeCount = computed(
    () => this.profiles().filter((p) => this.hasResume(p)).length
  );

  readonly availabilityCounts = computed<Record<AvailabilityFilter, number>>(() => {
    const list = this.profiles();
    return {
      ALL: list.length,
      BENCH: list.filter((p) => (p.capacityPercentage ?? 0) >= 100).length,
      AVAILABLE: list.filter((p) => (p.capacityPercentage ?? 0) >= 50).length,
      PARTIAL: list.filter((p) => {
        const cap = p.capacityPercentage ?? 0;
        return cap > 0 && cap < 100;
      }).length,
      FULL: list.filter((p) => (p.capacityPercentage ?? 0) === 0).length
    };
  });

  readonly filteredProfiles = computed(() => {
    const query = this.searchQuery().trim().toLowerCase();
    const availability = this.availabilityFilter();
    const department = this.departmentFilter();
    const seniority = this.seniorityFilter();

    return this.profiles().filter((profile) => {
      const cap = profile.capacityPercentage ?? 0;

      if (availability === 'BENCH' && cap < 100) return false;
      if (availability === 'AVAILABLE' && cap < 50) return false;
      if (availability === 'PARTIAL' && (cap <= 0 || cap >= 100)) return false;
      if (availability === 'FULL' && cap !== 0) return false;

      if (department !== 'ALL' && (profile.department?.trim() || '') !== department) {
        return false;
      }

      if (seniority !== 'ALL' && profile.seniorityLevel !== seniority) {
        return false;
      }

      if (!query) return true;

      const fullName = `${profile.firstName} ${profile.lastName}`.toLowerCase();
      const matchesIdentity =
        fullName.includes(query) ||
        profile.email.toLowerCase().includes(query) ||
        (profile.jobTitle?.toLowerCase().includes(query) ?? false) ||
        (profile.department?.toLowerCase().includes(query) ?? false);

      const matchesSkill = (profile.skills ?? []).some((s) =>
        s.skillName.toLowerCase().includes(query)
      );

      return matchesIdentity || matchesSkill;
    });
  });

  readonly hasActiveFilters = computed(
    () =>
      this.searchQuery().trim().length > 0 ||
      this.availabilityFilter() !== 'ALL' ||
      this.departmentFilter() !== 'ALL' ||
      this.seniorityFilter() !== 'ALL'
  );

  ngOnInit(): void {
    if (!this.isBrowser) {
      this.isLoading.set(false);
      return;
    }
    this.loadProfiles();
  }

  loadProfiles(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.profileService.getAllProfiles().subscribe({
      next: (data) => {
        this.profiles.set(data);
        this.isLoading.set(false);
      },
      error: (error: unknown) => {
        this.isLoading.set(false);
        this.errorMessage.set(
          extractErrorMessage(error, 'Failed to load employees directory. Please try again.')
        );
      }
    });
  }

  resetFilters(): void {
    this.searchQuery.set('');
    this.availabilityFilter.set('ALL');
    this.departmentFilter.set('ALL');
    this.seniorityFilter.set('ALL');
  }

  openDetailModal(profile: Profile): void {
    this.selectedEmployee.set(profile);
  }

  closeDetailModal(): void {
    this.selectedEmployee.set(null);
  }

  onResumeError(message: string): void {
    this.notify.warning(message);
  }

  hasResume(profile: Profile): boolean {
    return typeof profile.resumeUrl === 'string' && profile.resumeUrl.trim().length > 0;
  }

  getInitials(profile: Profile): string {
    const first = profile.firstName?.charAt(0) ?? '';
    const last = profile.lastName?.charAt(0) ?? '';
    return `${first}${last}`.toUpperCase() || '?';
  }

  getCapacityBadgeClass(capacity: number | null | undefined): string {
    const value = capacity ?? 0;
    if (value >= 80) return 'bg-emerald-50 text-emerald-700 border-emerald-200';
    if (value >= 40) return 'bg-blue-50 text-blue-700 border-blue-200';
    if (value > 0) return 'bg-amber-50 text-amber-700 border-amber-200';
    return 'bg-slate-100 text-slate-600 border-slate-200';
  }

  getCapacityBarClass(capacity: number | null | undefined): string {
    const value = capacity ?? 0;
    if (value >= 80) return 'bg-emerald-600';
    if (value >= 40) return 'bg-blue-600';
    if (value > 0) return 'bg-amber-500';
    return 'bg-slate-400';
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

  formatRole(role: string): string {
    return role
      .split('_')
      .map((w) => w.charAt(0) + w.slice(1).toLowerCase())
      .join(' ');
  }
}
