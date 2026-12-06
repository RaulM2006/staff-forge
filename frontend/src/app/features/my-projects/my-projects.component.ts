import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AllocationService } from '../../core/services/allocation.service';
import { MyAllocation } from '../../core/models/allocation.model';
import { ProjectStatus } from '../../core/models/project.model';

export type AllocationViewFilter = 'CURRENT' | 'ALL';

@Component({
  selector: 'app-my-projects',
  standalone: true,
  imports: [CommonModule, FormsModule, DatePipe],
  templateUrl: './my-projects.component.html',
  styleUrl: './my-projects.component.scss'
})
export class MyProjectsComponent implements OnInit {
  private readonly allocationService = inject(AllocationService);

  readonly allocations = signal<MyAllocation[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly searchQuery = signal('');
  readonly viewFilter = signal<AllocationViewFilter>('CURRENT');

  readonly currentAllocations = computed(() =>
    this.allocations().filter((allocation) => this.isCurrentAllocation(allocation))
  );

  readonly filteredAllocations = computed(() => {
    const query = this.searchQuery().trim().toLowerCase();
    const baseList =
      this.viewFilter() === 'CURRENT' ? this.currentAllocations() : this.allocations();

    if (!query) {
      return baseList;
    }

    return baseList.filter((item) => {
      const projectMatch =
        item.projectName.toLowerCase().includes(query) ||
        (item.projectDescription?.toLowerCase().includes(query) ?? false);
      const roleMatch =
        item.positionTitle.toLowerCase().includes(query) ||
        item.seniorityLevel.toLowerCase().includes(query);
      const pmMatch =
        (item.projectManagerName?.toLowerCase().includes(query) ?? false) ||
        (item.projectManagerEmail?.toLowerCase().includes(query) ?? false);

      return projectMatch || roleMatch || pmMatch;
    });
  });

  readonly totalCurrentAllocation = computed(() =>
    this.currentAllocations().reduce((sum, item) => sum + item.allocationPercentage, 0)
  );

  readonly remainingCapacity = computed(() =>
    Math.max(0, 100 - this.totalCurrentAllocation())
  );

  readonly cappedAllocationBarWidth = computed(() =>
    Math.min(100, this.totalCurrentAllocation())
  );

  ngOnInit(): void {
    this.loadMyAllocations();
  }

  loadMyAllocations(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.allocationService.getMyAllocations().subscribe({
      next: (data) => {
        this.allocations.set(data);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.errorMessage.set('Failed to load your project assignments. Please try again.');
      }
    });
  }

  isCurrentAllocation(allocation: MyAllocation): boolean {
    if (allocation.projectStatus === 'COMPLETED' || allocation.projectStatus === 'CANCELLED') {
      return false;
    }
    if (!allocation.endDate) {
      return true;
    }
    return allocation.endDate >= this.todayIsoDate();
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
    const now = new Date();
    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
