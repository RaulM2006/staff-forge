import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { extractErrorMessage, isGloballyHandledError } from '../../../core/http/http-error.util';
import { NotificationService } from '../../../core/services/notification.service';
import { SkillService } from '../../../core/services/skill.service';
import { CreateSkillRequest, Skill } from '../../../core/models/skill.model';

@Component({
  selector: 'app-skill-catalog',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, DatePipe],
  templateUrl: './skill-catalog.component.html',
  styleUrl: './skill-catalog.component.scss'
})
export class SkillCatalogComponent implements OnInit {
  private readonly skillService = inject(SkillService);
  private readonly fb = inject(FormBuilder);
  private readonly notify = inject(NotificationService);

  readonly skills = signal<Skill[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly searchQuery = signal('');

  // Add Skill Modal State
  readonly isAddModalOpen = signal(false);
  readonly isSubmitting = signal(false);
  readonly modalErrorMessage = signal<string | null>(null);

  // Delete Confirmation State
  readonly skillToDelete = signal<Skill | null>(null);
  readonly isDeleting = signal(false);

  readonly addSkillForm = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    category: ['', [Validators.maxLength(50)]],
    description: ['']
  });

  readonly filteredSkills = computed(() => {
    const query = this.searchQuery().trim().toLowerCase();
    const list = this.skills();

    if (!query) {
      return list;
    }

    return list.filter((skill) =>
      skill.name.toLowerCase().includes(query) ||
      (skill.category && skill.category.toLowerCase().includes(query)) ||
      (skill.description && skill.description.toLowerCase().includes(query))
    );
  });

  get nameControl() {
    return this.addSkillForm.get('name');
  }

  get categoryControl() {
    return this.addSkillForm.get('category');
  }

  ngOnInit(): void {
    this.loadSkills();
  }

  loadSkills(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.skillService.getSkills().subscribe({
      next: (data) => {
        this.skills.set(data);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.errorMessage.set('Failed to load skills from server. Please try again.');
      }
    });
  }

  openAddModal(): void {
    this.addSkillForm.reset();
    this.modalErrorMessage.set(null);
    this.isAddModalOpen.set(true);
  }

  closeAddModal(): void {
    if (this.isSubmitting()) return;
    this.isAddModalOpen.set(false);
    this.modalErrorMessage.set(null);
    this.addSkillForm.reset();
  }

  onSaveSkill(): void {
    if (this.addSkillForm.invalid) {
      this.addSkillForm.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.modalErrorMessage.set(null);

    const { name, category, description } = this.addSkillForm.getRawValue();
    const payload: CreateSkillRequest = {
      name: (name ?? '').trim(),
      category: category?.trim() ? category.trim() : null,
      description: description?.trim() ? description.trim() : null
    };

    this.skillService.createSkill(payload).subscribe({
      next: (created) => {
        this.skills.update((current) => [...current, created]);
        this.isSubmitting.set(false);
        this.isAddModalOpen.set(false);
        this.notify.success(`Skill "${created.name}" created successfully.`);
      },
      error: (error: unknown) => {
        this.isSubmitting.set(false);

        const fallback = error instanceof HttpErrorResponse && error.status === 409
          ? `A skill named "${payload.name}" already exists.`
          : 'Failed to create skill. Please try again.';

        // Inline error inside the modal for every error type (the modal stays open).
        this.modalErrorMessage.set(extractErrorMessage(error, fallback));
      }
    });
  }

  confirmDelete(skill: Skill): void {
    this.skillToDelete.set(skill);
  }

  cancelDelete(): void {
    if (this.isDeleting()) return;
    this.skillToDelete.set(null);
  }

  executeDelete(): void {
    const target = this.skillToDelete();
    if (!target) return;

    this.isDeleting.set(true);

    this.skillService.deleteSkill(target.id).subscribe({
      next: () => {
        this.skills.update((current) => current.filter((s) => s.id !== target.id));
        this.isDeleting.set(false);
        this.skillToDelete.set(null);
        this.notify.success(`Skill "${target.name}" was deleted successfully.`);
      },
      error: (error: unknown) => {
        this.isDeleting.set(false);
        this.skillToDelete.set(null);
        if (!isGloballyHandledError(error)) {
          this.notify.error(extractErrorMessage(error, `Failed to delete skill "${target.name}".`));
        }
      }
    });
  }
}
