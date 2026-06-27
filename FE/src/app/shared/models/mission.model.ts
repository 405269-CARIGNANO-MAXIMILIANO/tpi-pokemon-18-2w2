export type MissionCategory = 'DAILY' | 'WEEKLY';
export type MissionStatus = 'IN_PROGRESS' | 'COMPLETED' | 'CLAIMED';
export type MissionBonusStatus = 'LOCKED' | 'UNLOCKED' | 'CLAIMED';

export interface PlayerMissionDto {
  id: string;
  name: string;
  description: string;
  category: MissionCategory;
  currentProgress: number;
  targetValue: number;
  status: MissionStatus;
  creditsReward: number;
  expReward: number;
  resolvedParam: string | null;
  assignedAt: string;
}

export interface MissionBonusStatusDto {
  category: MissionCategory;
  status: MissionBonusStatus;
  creditsReward: number;
  expReward: number;
}

export interface PlayerMissionsOverviewDto {
  daily: PlayerMissionDto[];
  weekly: PlayerMissionDto[];
  dailyBonus: MissionBonusStatusDto;
  weeklyBonus: MissionBonusStatusDto;
}

export interface PlayerMissionClaimResponseDto {
  missionId: string | null;
  creditsAwarded: number;
  expAwarded: number;
  leveledUp: boolean;
  bonusUnlocked: boolean;
}
