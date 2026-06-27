import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnInit,
  inject,
} from '@angular/core';
import { MissionService } from '../../core/services/mission.service';
import { PlayerService } from '../../core/services/player.service';
import { LoadingSpinnerComponent } from '../../shared/components/loading-spinner/loading-spinner.component';
import type {
  MissionBonusStatusDto,
  MissionCategory,
  PlayerMissionDto,
  PlayerMissionsOverviewDto,
} from '../../shared/models/mission.model';

interface ClaimFeedback {
  creditsAwarded: number;
  expAwarded: number;
  leveledUp: boolean;
  bonusUnlocked: boolean;
}

@Component({
  selector: 'app-missions-page',
  standalone: true,
  imports: [LoadingSpinnerComponent],
  templateUrl: './missions.page.html',
  styleUrl: './missions.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MissionsPage implements OnInit {
  private readonly missionService = inject(MissionService);
  private readonly playerService = inject(PlayerService);
  private readonly cdr = inject(ChangeDetectorRef);

  overview: PlayerMissionsOverviewDto | null = null;
  loading = true;
  activeTab: MissionCategory = 'DAILY';

  claimingId: string | null = null;
  claimingBonus: MissionCategory | null = null;

  feedback: ClaimFeedback | null = null;
  feedbackTimer: ReturnType<typeof setTimeout> | null = null;

  ngOnInit(): void {
    this.load();
  }

  private load(): void {
    this.loading = true;
    this.missionService.getOverview().subscribe({
      next: data => {
        this.overview = data;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.cdr.markForCheck();
      },
    });
  }

  get activeMissions(): PlayerMissionDto[] {
    if (!this.overview) return [];
    return this.activeTab === 'DAILY' ? this.overview.daily : this.overview.weekly;
  }

  get activeBonus(): MissionBonusStatusDto | null {
    if (!this.overview) return null;
    return this.activeTab === 'DAILY' ? this.overview.dailyBonus : this.overview.weeklyBonus;
  }

  get completedCount(): number {
    return this.activeMissions.filter(m => m.status === 'COMPLETED' || m.status === 'CLAIMED').length;
  }

  progressPercent(m: PlayerMissionDto): number {
    if (m.targetValue === 0) return 100;
    return Math.min(Math.round((m.currentProgress / m.targetValue) * 100), 100);
  }

  setTab(tab: MissionCategory): void {
    this.activeTab = tab;
    this.cdr.markForCheck();
  }

  claim(mission: PlayerMissionDto): void {
    if (mission.status !== 'COMPLETED' || this.claimingId) return;
    this.claimingId = mission.id;
    this.cdr.markForCheck();

    this.missionService.claimMission(mission.id).subscribe({
      next: result => {
        mission.status = 'CLAIMED';
        this.claimingId = null;
        this.playerService.refreshMe();
        this.showFeedback(result.creditsAwarded, result.expAwarded, result.leveledUp, result.bonusUnlocked);
        if (result.bonusUnlocked && this.overview) {
          const bonus = this.activeTab === 'DAILY'
            ? this.overview.dailyBonus
            : this.overview.weeklyBonus;
          bonus.status = 'UNLOCKED';
        }
        this.cdr.markForCheck();
      },
      error: () => {
        this.claimingId = null;
        this.cdr.markForCheck();
      },
    });
  }

  claimBonus(): void {
    if (!this.activeBonus || this.activeBonus.status !== 'UNLOCKED' || this.claimingBonus) return;
    this.claimingBonus = this.activeTab;
    this.cdr.markForCheck();

    this.missionService.claimBonus(this.activeTab).subscribe({
      next: result => {
        if (this.overview) {
          const bonus = this.activeTab === 'DAILY'
            ? this.overview.dailyBonus
            : this.overview.weeklyBonus;
          bonus.status = 'CLAIMED';
        }
        this.claimingBonus = null;
        this.playerService.refreshMe();
        this.showFeedback(result.creditsAwarded, result.expAwarded, result.leveledUp, false);
        this.cdr.markForCheck();
      },
      error: () => {
        this.claimingBonus = null;
        this.cdr.markForCheck();
      },
    });
  }

  private showFeedback(credits: number, exp: number, leveledUp: boolean, bonusUnlocked: boolean): void {
    if (this.feedbackTimer) clearTimeout(this.feedbackTimer);
    this.feedback = { creditsAwarded: credits, expAwarded: exp, leveledUp, bonusUnlocked };
    this.cdr.markForCheck();
    this.feedbackTimer = setTimeout(() => {
      this.feedback = null;
      this.cdr.markForCheck();
    }, 3500);
  }

  statusLabel(status: PlayerMissionDto['status']): string {
    return { IN_PROGRESS: 'IN PROGRESS', COMPLETED: 'COMPLETED!', CLAIMED: 'CLAIMED' }[status];
  }

  statusColor(status: PlayerMissionDto['status']): string {
    return {
      IN_PROGRESS: 'bg-gray-100 text-gray-500',
      COMPLETED:   'bg-[#f8c52c] text-[#232323]',
      CLAIMED:     'bg-[#b2ffe3] text-[#232323]',
    }[status];
  }

  bonusIcon(status: MissionBonusStatusDto['status']): string {
    return { LOCKED: '🔒', UNLOCKED: '🎁', CLAIMED: '✅' }[status];
  }
}
