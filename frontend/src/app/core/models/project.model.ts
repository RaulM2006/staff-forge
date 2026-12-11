export type ProjectStatus = 'PLANNED' | 'ACTIVE' | 'ON_HOLD' | 'COMPLETED' | 'CANCELLED';

export type SeniorityLevel = 'JUNIOR' | 'MID' | 'SENIOR' | 'LEAD';

export interface ProjectPosition {
  id: number;
  title: string;
  description: string | null;
  seniorityLevel: SeniorityLevel;
  createdAt?: string;
}

export interface Project {
  id: number;
  name: string;
  description: string | null;
  startDate: string;
  endDate: string | null;
  status: ProjectStatus;
  createdAt?: string;
  positions: ProjectPosition[];
}

export interface CreateProjectRequest {
  name: string;
  description?: string | null;
  startDate: string;
  endDate?: string | null;
  status?: ProjectStatus;
}

export interface CreateProjectPositionRequest {
  title: string;
  description?: string | null;
  seniorityLevel: SeniorityLevel;
}

export interface EngineerMatch {
  rank: number;
  userId: number;
  profileId: number;
  firstName: string;
  lastName: string;
  email: string;
  jobTitle: string;
  department: string | null;
  seniorityLevel: SeniorityLevel;
  availableCapacityPercentage: number;
  matchedSkillsCount: number;
  requiredSkillsCount: number;
  matchedSkills: string[];
  benchDays: number;
  skillMatchScore: number;
  experienceProximityScore: number;
  benchTimeScore: number;
  finalScore: number;
}
