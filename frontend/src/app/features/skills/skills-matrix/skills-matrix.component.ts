import { CommonModule, isPlatformBrowser } from '@angular/common';
import { Component, OnInit, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { extractErrorMessage } from '../../../core/http/http-error.util';
import { EmployeeSkill, ProficiencyLevel, Profile } from '../../../core/models/profile.model';
import { Skill } from '../../../core/models/skill.model';
import { NotificationService } from '../../../core/services/notification.service';
import { ProfileService } from '../../../core/services/profile.service';
import { SkillService } from '../../../core/services/skill.service';
import { ViewResumeButtonComponent } from '../../../shared/components/view-resume-button/view-resume-button.component';

export type MatrixViewMode = 'MATRIX' | 'COVERAGE';

const PROFICIENCY_RANK: Record<ProficiencyLevel, number> = {
  BEGINNER: 1,
  INTERMEDIATE: 2,
  ADVANCED: 3,
  EXPERT: 4
};

export interface SkillCoverageItem {
  skill: Skill;
  totalEngineers: number;
  counts: Record<ProficiencyLevel, number>;
  topHolders: { profile: Profile; skill: EmployeeSkill }[];
}

@Component({
  selector: 'app-skills-matrix',
  standalone: true,
  imports: [CommonModule, FormsModule, ViewResumeButtonComponent],
  templateUrl: './skills-matrix.component.html',
  styleUrl: './skills-matrix.component.scss'
})
export class SkillsMatrixComponent implements OnInit {
  private readonly profileService = inject(ProfileService);
  private readonly skillService = inject(SkillService);
  private readonly notify = inject(NotificationService);
  private readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));

  readonly profiles = signal<Profile[]>([]);
  readonly skills = signal<Skill[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);

  readonly viewMode = signal<MatrixViewMode>('MATRIX');
  readonly searchQuery = signal('');
  readonly categoryFilter = signal('ALL');
  readonly departmentFilter = signal('ALL');
  readonly minProficiency = signal<'ALL' | ProficiencyLevel>('ALL');
  readonly onlyAvailable = signal(false);

  readonly selectedEmployee = signal<Profile | null>(null);

  readonly proficiencyOptions: { value: 'ALL' | ProficiencyLevel; label: string }[] = [
    { value: 'ALL', label: 'Any Proficiency' },
    { value: 'BEGINNER', label: 'Beginner+' },
    { value: 'INTERMEDIATE', label: 'Intermediate+' },
    { value: 'ADVANCED', label: 'Advanced+' },
    { value: 'EXPERT', label: 'Expert Only' }
  ];

  readonly categories = computed(() => {
    const set = new Set<string>();
    for (const s of this.skills()) {
      if (s.category?.trim()) {
        set.add(s.category.trim());
      }
    }
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  });

  readonly departments = computed(() => {
    const set = new Set<string>();
    for (const p of this.profiles()) {
      if (p.department?.trim()) {
        set.add(p.department.trim());
      }
    }
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  });

  readonly filteredSkills = computed(() => {
    const category = this.categoryFilter();
    const query = this.searchQuery().trim().toLowerCase();

    const byCategory = this.skills().filter((s) => {
      if (category !== 'ALL' && (s.category?.trim() || '') !== category) {
        return false;
      }
      return true;
    });

    if (!query) {
      return byCategory;
    }

    const skillMatches = byCategory.filter(
      (s) =>
        s.name.toLowerCase().includes(query) ||
        (s.category?.toLowerCase().includes(query) ?? false)
    );

    // If the user searched for an engineer name instead of a skill, keep all category skills visible
    return skillMatches.length > 0 ? skillMatches : byCategory;
  });

  readonly filteredProfiles = computed(() => {
    const department = this.departmentFilter();
    const onlyAvail = this.onlyAvailable();
    const minProf = this.minProficiency();
    const query = this.searchQuery().trim().toLowerCase();
    const visibleSkillIds = new Set(this.filteredSkills().map((s) => s.id));

    return this.profiles().filter((profile) => {
      if (department !== 'ALL' && (profile.department?.trim() || '') !== department) {
        return false;
      }
      if (onlyAvail && (profile.capacityPercentage ?? 0) < 50) {
        return false;
      }

      if (minProf !== 'ALL') {
        const threshold = PROFICIENCY_RANK[minProf];
        const hasQualifyingSkill = (profile.skills ?? []).some(
          (es) => visibleSkillIds.has(es.skillId) && PROFICIENCY_RANK[es.proficiencyLevel] >= threshold
        );
        if (!hasQualifyingSkill) {
          return false;
        }
      }

      if (!query) return true;

      const fullName = `${profile.firstName} ${profile.lastName}`.toLowerCase();
      const matchesPerson =
        fullName.includes(query) ||
        (profile.jobTitle?.toLowerCase().includes(query) ?? false) ||
        (profile.department?.toLowerCase().includes(query) ?? false);

      const matchesSkill = (profile.skills ?? []).some((es) =>
        es.skillName.toLowerCase().includes(query)
      );

      return matchesPerson || matchesSkill;
    });
  });

  /** Fast lookup map: `${profile.id}:${skillId}` -> EmployeeSkill */
  readonly skillLookup = computed(() => {
    const map = new Map<string, EmployeeSkill>();
    for (const profile of this.profiles()) {
      for (const es of profile.skills ?? []) {
        map.set(`${profile.id}:${es.skillId}`, es);
      }
    }
    return map;
  });

  readonly coverageList = computed<SkillCoverageItem[]>(() => {
    const activeProfiles = this.filteredProfiles();
    const minProf = this.minProficiency();
    const threshold = minProf === 'ALL' ? 0 : PROFICIENCY_RANK[minProf];

    return this.filteredSkills()
      .map((skill) => {
        const counts: Record<ProficiencyLevel, number> = {
          EXPERT: 0,
          ADVANCED: 0,
          INTERMEDIATE: 0,
          BEGINNER: 0
        };
        const holders: { profile: Profile; skill: EmployeeSkill }[] = [];

        for (const profile of activeProfiles) {
          const match = (profile.skills ?? []).find((es) => es.skillId === skill.id);
          if (match && PROFICIENCY_RANK[match.proficiencyLevel] >= threshold) {
            counts[match.proficiencyLevel]++;
            holders.push({ profile, skill: match });
          }
        }

        holders.sort(
          (a, b) =>
            PROFICIENCY_RANK[b.skill.proficiencyLevel] - PROFICIENCY_RANK[a.skill.proficiencyLevel] ||
            b.skill.yearsOfExperience - a.skill.yearsOfExperience
        );

        return {
          skill,
          totalEngineers: holders.length,
          counts,
          topHolders: holders
        };
      })
      .sort((a, b) => b.totalEngineers - a.totalEngineers || a.skill.name.localeCompare(b.skill.name));
  });

  // ── KPI Computeds ──────────────────────────────────────────────────────────

  readonly coveredSkillsCount = computed(() => {
    const usedIds = new Set<number>();
    for (const p of this.profiles()) {
      for (const s of p.skills ?? []) {
        usedIds.add(s.skillId);
      }
    }
    return this.skills().filter((s) => usedIds.has(s.id)).length;
  });

  readonly avgSkillsPerEngineer = computed(() => {
    const list = this.profiles();
    if (list.length === 0) return '0.0';
    const total = list.reduce((sum, p) => sum + (p.skills?.length ?? 0), 0);
    return (total / list.length).toFixed(1);
  });

  readonly expertCompetenciesCount = computed(() => {
    let count = 0;
    for (const p of this.profiles()) {
      for (const s of p.skills ?? []) {
        if (s.proficiencyLevel === 'EXPERT') count++;
      }
    }
    return count;
  });

  readonly lowCoverageSkillsCount = computed(() => {
    const counts = new Map<number, number>();
    for (const p of this.profiles()) {
      for (const s of p.skills ?? []) {
        counts.set(s.skillId, (counts.get(s.skillId) ?? 0) + 1);
      }
    }
    return this.skills().filter((s) => (counts.get(s.id) ?? 0) <= 1).length;
  });

  readonly hasActiveFilters = computed(
    () =>
      this.searchQuery().trim().length > 0 ||
      this.categoryFilter() !== 'ALL' ||
      this.departmentFilter() !== 'ALL' ||
      this.minProficiency() !== 'ALL' ||
      this.onlyAvailable()
  );

  ngOnInit(): void {
    if (!this.isBrowser) {
      this.isLoading.set(false);
      return;
    }
    this.loadMatrix();
  }

  loadMatrix(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    forkJoin({
      profiles: this.profileService.getAllProfiles(),
      skills: this.skillService.getSkills()
    }).subscribe({
      next: ({ profiles, skills }) => {
        this.profiles.set(profiles);
        this.skills.set(
          [...skills].sort(
            (a, b) =>
              (a.category ?? '').localeCompare(b.category ?? '') || a.name.localeCompare(b.name)
          )
        );
        this.isLoading.set(false);
      },
      error: (error: unknown) => {
        this.isLoading.set(false);
        this.errorMessage.set(
          extractErrorMessage(error, 'Failed to load skills matrix. Please try again.')
        );
      }
    });
  }

  resetFilters(): void {
    this.searchQuery.set('');
    this.categoryFilter.set('ALL');
    this.departmentFilter.set('ALL');
    this.minProficiency.set('ALL');
    this.onlyAvailable.set(false);
  }

  getCellSkill(profileId: number, skillId: number): EmployeeSkill | null {
    const found = this.skillLookup().get(`${profileId}:${skillId}`);
    if (!found) return null;

    const minProf = this.minProficiency();
    if (minProf !== 'ALL' && PROFICIENCY_RANK[found.proficiencyLevel] < PROFICIENCY_RANK[minProf]) {
      return null;
    }
    return found;
  }

  getProficiencyShort(level: ProficiencyLevel): string {
    switch (level) {
      case 'EXPERT':
        return 'E';
      case 'ADVANCED':
        return 'A';
      case 'INTERMEDIATE':
        return 'I';
      case 'BEGINNER':
        return 'B';
    }
  }

  getProficiencyCellClass(level: ProficiencyLevel): string {
    switch (level) {
      case 'EXPERT':
        return 'bg-emerald-100 text-emerald-800 border-emerald-300';
      case 'ADVANCED':
        return 'bg-blue-100 text-blue-800 border-blue-300';
      case 'INTERMEDIATE':
        return 'bg-teal-100 text-teal-800 border-teal-300';
      case 'BEGINNER':
        return 'bg-amber-100 text-amber-800 border-amber-300';
    }
  }

  openEmployeeModal(profile: Profile): void {
    this.selectedEmployee.set(profile);
  }

  closeEmployeeModal(): void {
    this.selectedEmployee.set(null);
  }

  hasResume(profile: Profile): boolean {
    return typeof profile.resumeUrl === 'string' && profile.resumeUrl.trim().length > 0;
  }

  onResumeError(message: string): void {
    this.notify.warning(message);
  }

  getInitials(profile: Profile): string {
    const first = profile.firstName?.charAt(0) ?? '';
    const last = profile.lastName?.charAt(0) ?? '';
    return `${first}${last}`.toUpperCase() || '?';
  }
}
