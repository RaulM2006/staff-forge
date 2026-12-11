export interface UtilizationRate {
  utilizationRate: number;
  totalAllocatedPercentage: number;
  totalCapacityPercentage: number;
  totalEngineers: number;
  allocatedEngineers: number;
}

export interface BenchCount {
  benchCount: number;
  totalEngineers: number;
  benchPercentage: number;
}

export interface DemandedSkill {
  skillId: number;
  skillName: string;
  category: string | null;
  demandCount: number;
}

export interface AnalyticsSummary {
  utilization: UtilizationRate;
  bench: BenchCount;
  topDemandedSkills: DemandedSkill[];
}