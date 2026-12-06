import { ProjectStatus, SeniorityLevel } from './project.model';

export interface MyAllocation {
  id: number;
  projectId: number;
  projectName: string;
  projectDescription: string | null;
  projectStatus: ProjectStatus;
  projectManagerName: string | null;
  projectManagerEmail: string | null;
  positionId: number;
  positionTitle: string;
  seniorityLevel: SeniorityLevel;
  allocationPercentage: number;
  startDate: string;
  endDate: string | null;
  createdAt?: string;
}
