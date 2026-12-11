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

export interface AllocationOverview {
  id: number;
  employeeId: number;
  employeeName: string;
  employeeEmail: string;
  jobTitle: string | null;
  department: string | null;
  employeeSeniorityLevel: SeniorityLevel | null;
  availableCapacityPercentage: number | null;
  positionId: number;
  positionTitle: string;
  positionSeniorityLevel: SeniorityLevel;
  projectId: number;
  projectName: string;
  projectStatus: ProjectStatus;
  projectManagerName: string | null;
  allocationPercentage: number;
  startDate: string;
  endDate: string | null;
  createdAt?: string;
}

export interface CreateAllocationRequest {
  employeeId: number;
  positionId: number;
  allocationPercentage: number;
  startDate?: string | null;
  endDate?: string | null;
}

export interface AllocationResponse {
  id: number;
  employeeId: number;
  employeeName: string;
  positionId: number;
  positionTitle: string;
  projectId: number | null;
  projectName: string | null;
  allocationPercentage: number;
  remainingCapacityPercentage: number;
  startDate: string;
  endDate: string | null;
  createdAt?: string;
}

export interface AllocationOverview {
  id: number;
  employeeId: number;
  employeeName: string;
  employeeEmail: string;
  jobTitle: string | null;
  department: string | null;
  employeeSeniorityLevel: SeniorityLevel | null;
  availableCapacityPercentage: number | null;
  positionId: number;
  positionTitle: string;
  positionSeniorityLevel: SeniorityLevel;
  projectId: number;
  projectName: string;
  projectStatus: ProjectStatus;
  projectManagerName: string | null;
  allocationPercentage: number;
  startDate: string;
  endDate: string | null;
  createdAt?: string;
}
