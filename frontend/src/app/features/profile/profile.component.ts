import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { extractErrorMessage, isGloballyHandledError } from '../../core/http/http-error.util';
import { NotificationService } from '../../core/services/notification.service';
import { ProfileService } from '../../core/services/profile.service';
import { SkillService } from '../../core/services/skill.service';
import { EmployeeSkill, ProficiencyLevel, Profile } from '../../core/models/profile.model';
import { Skill } from '../../core/models/skill.model';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss'
})
export class ProfileComponent implements OnInit {
  private readonly profileService = inject(ProfileService);
  private readonly skillService = inject(SkillService);
  private readonly fb = inject(FormBuilder);
  private readonly notify = inject(NotificationService);

  readonly profile = signal<Profile | null>(null);
  readonly globalSkills = signal<Skill[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);

  readonly isAddingSkill = signal(false);
  readonly addSkillError = signal<string | null>(null);
  readonly removingSkillId = signal<number | null>(null);

  private static readonly MAX_RESUME_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB
  readonly isUploadingResume = signal(false);
  readonly isOpeningResume = signal(false);
  readonly resumeError = signal<string | null>(null);

  readonly proficiencyLevels: { value: ProficiencyLevel; label: string; description: string }[] = [
    { value: 'BEGINNER', label: 'Beginner', description: 'Basic understanding and limited practical experience' },
    { value: 'INTERMEDIATE', label: 'Intermediate', description: 'Practical application and autonomous working knowledge' },
    { value: 'ADVANCED', label: 'Advanced', description: 'Deep technical competence and problem-solving ability' },
    { value: 'EXPERT', label: 'Expert', description: 'Mastery, authority, and ability to mentor others' }
  ];

  readonly addSkillForm = this.fb.group({
    skillId: ['', [Validators.required]],
    proficiencyLevel: ['INTERMEDIATE' as ProficiencyLevel, [Validators.required]],
    yearsOfExperience: [1, [Validators.required, Validators.min(0), Validators.max(50)]]
  });

  readonly hasResume = computed(() => {
    const url = this.profile()?.resumeUrl;
    return typeof url === 'string' && url.trim().length > 0;
  });

  readonly userInitials = computed(() => {
    const p = this.profile();
    if (!p) return '??';
    const first = p.firstName ? p.firstName.charAt(0) : '';
    const last = p.lastName ? p.lastName.charAt(0) : '';
    return `${first}${last}`.toUpperCase() || 'U';
  });

  readonly associatedSkillIds = computed(() => {
    const p = this.profile();
    if (!p || !p.skills) return new Set<number>();
    return new Set<number>(p.skills.map((s) => s.skillId));
  });

  readonly availableSkills = computed(() => {
    const existing = this.associatedSkillIds();
    return this.globalSkills().map((skill) => ({
      ...skill,
      isAlreadyAdded: existing.has(skill.id)
    }));
  });

  get skillIdControl() {
    return this.addSkillForm.get('skillId');
  }

  get proficiencyLevelControl() {
    return this.addSkillForm.get('proficiencyLevel');
  }

  get yearsOfExperienceControl() {
    return this.addSkillForm.get('yearsOfExperience');
  }

  ngOnInit(): void {
    this.loadProfileAndCatalog();
  }

  loadProfileAndCatalog(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    let profileLoaded = false;
    let catalogLoaded = false;

    const checkDone = () => {
      if (profileLoaded && catalogLoaded) {
        this.isLoading.set(false);
      }
    };

    this.profileService.getMyProfile().subscribe({
      next: (data) => {
        this.profile.set(data);
        profileLoaded = true;
        checkDone();
      },
      error: () => {
        profileLoaded = true;
        this.errorMessage.set('Failed to load profile details. Please try again.');
        this.isLoading.set(false);
      }
    });

    this.skillService.getSkills().subscribe({
      next: (skills) => {
        this.globalSkills.set(skills);
        catalogLoaded = true;
        checkDone();
      },
      error: (error: unknown) => {
        catalogLoaded = true;
        checkDone();
        // The profile itself is still usable; just warn that the catalog dropdown is empty.
        if (!isGloballyHandledError(error)) {
          this.notify.warning('Could not load the skill catalog. Adding new skills is temporarily unavailable.');
        }
      }
    });
  }

  onAddSkill(): void {
    if (this.addSkillForm.invalid) {
      this.addSkillForm.markAllAsTouched();
      return;
    }

    this.isAddingSkill.set(true);
    this.addSkillError.set(null);

    const { skillId, proficiencyLevel, yearsOfExperience } = this.addSkillForm.getRawValue();

    const selectedSkillId = Number(skillId);
    const selectedProficiency = (proficiencyLevel ?? 'INTERMEDIATE') as ProficiencyLevel;
    const selectedYears = Number(yearsOfExperience ?? 0);

    this.profileService.addSkill({
      skillId: selectedSkillId,
      proficiencyLevel: selectedProficiency,
      yearsOfExperience: selectedYears
    }).subscribe({
      next: (newSkill) => {
        this.profile.update((current) => {
          if (!current) return current;
          return {
            ...current,
            skills: [...current.skills, newSkill]
          };
        });

        this.isAddingSkill.set(false);
        this.addSkillForm.reset({
          skillId: '',
          proficiencyLevel: 'INTERMEDIATE',
          yearsOfExperience: 1
        });
        this.notify.success(`Added "${newSkill.skillName}" to your profile.`);
      },
      error: (error: unknown) => {
        this.isAddingSkill.set(false);

        const fallback = error instanceof HttpErrorResponse && error.status === 409
          ? 'This skill is already associated with your profile.'
          : 'Failed to add skill. Please try again.';

        // Inline message keeps the context next to the form for every error type.
        this.addSkillError.set(extractErrorMessage(error, fallback));
      }
    });
  }

  onRemoveSkill(skill: EmployeeSkill): void {
    if (this.removingSkillId() !== null) return;

    this.removingSkillId.set(skill.skillId);

    this.profileService.removeSkill(skill.skillId).subscribe({
      next: () => {
        this.profile.update((current) => {
          if (!current) return current;
          return {
            ...current,
            skills: current.skills.filter((s) => s.skillId !== skill.skillId)
          };
        });

        this.removingSkillId.set(null);
        this.notify.success(`Removed "${skill.skillName}" from your profile.`);
      },
      error: (error: unknown) => {
        this.removingSkillId.set(null);
        if (!isGloballyHandledError(error)) {
          this.notify.error(
            extractErrorMessage(error, `Failed to remove "${skill.skillName}". Please try again.`)
          );
        }
      }
    });
  }

  onResumeFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement | null;
    const file = input?.files?.[0];
    if (!file) {
      return;
    }

    this.resumeError.set(null);

    const isPdf =
      file.type === 'application/pdf' ||
      file.name.toLowerCase().endsWith('.pdf');

    if (!isPdf) {
      this.resumeError.set('Only PDF files (.pdf) are allowed.');
      if (input) input.value = '';
      return;
    }

    if (file.size === 0) {
      this.resumeError.set('The selected PDF file is empty.');
      if (input) input.value = '';
      return;
    }

    if (file.size > ProfileComponent.MAX_RESUME_SIZE_BYTES) {
      this.resumeError.set('Resume file size cannot exceed 10 MB.');
      if (input) input.value = '';
      return;
    }

    this.isUploadingResume.set(true);

    this.profileService.uploadResume(file).subscribe({
      next: (updatedProfile) => {
        this.profile.set(updatedProfile);
        this.isUploadingResume.set(false);
        if (input) input.value = '';
        this.notify.success('Your PDF resume was uploaded successfully.');
      },
      error: (error: unknown) => {
        this.isUploadingResume.set(false);
        if (input) input.value = '';

        if (error instanceof HttpErrorResponse) {
          if (error.status === 413) {
            this.resumeError.set('Resume file size exceeds the 10 MB limit.');
          } else if (error.error?.message && typeof error.error.message === 'string') {
            this.resumeError.set(error.error.message);
          } else {
            this.resumeError.set('Failed to upload resume. Please try again.');
          }
        } else {
          this.resumeError.set('An unexpected error occurred while uploading your resume.');
        }
      }
    });
  }

  onViewMyResume(): void {
    if (this.isOpeningResume() || !this.hasResume()) {
      return;
    }

    this.isOpeningResume.set(true);
    this.resumeError.set(null);

    this.profileService.getMyResume().subscribe({
      next: (blob) => {
        this.isOpeningResume.set(false);
        const opened = this.profileService.openResumeBlob(blob);
        if (!opened) {
          this.resumeError.set('Pop-up was blocked by your browser. Please allow pop-ups to view your resume.');
        }
      },
      error: (error: unknown) => {
        this.isOpeningResume.set(false);
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.resumeError.set('Resume file could not be found. Please upload it again.');
        } else {
          this.resumeError.set('Failed to open your resume. Please try again.');
        }
      }
    });
  }
}
