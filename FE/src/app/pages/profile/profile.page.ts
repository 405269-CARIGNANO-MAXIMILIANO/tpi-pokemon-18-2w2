import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnInit,
  inject
} from '@angular/core';
import { DatePipe } from '@angular/common';
import { PlayerService } from '../../core/services/player.service';
import type { Player, PlayerStats, GameHistory } from '../../shared/models/player.model';
import { AvatarComponent, PageLayoutComponent } from '../../shared/components';

@Component({
  selector: 'app-profile-page',
  standalone: true,
  imports: [DatePipe, AvatarComponent, PageLayoutComponent],
  templateUrl: './profile.page.html',
  styleUrl: './profile.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ProfilePage implements OnInit {
  private readonly playerService = inject(PlayerService);
  private readonly cdr = inject(ChangeDetectorRef);

  player: Player | null = null;
  stats: PlayerStats | null = null;
  history: GameHistory[] = [];
  hasMore = false;

  loadingPlayer = true;
  loadingStats = true;
  loadingHistory = true;

  ngOnInit(): void {
    this.playerService.getMe().subscribe({
      next: p => { this.player = p; this.loadingPlayer = false; this.cdr.markForCheck(); }
    });
    this.playerService.getStats().subscribe({
      next: s => { this.stats = s; this.loadingStats = false; this.cdr.markForCheck(); }
    });
    this.playerService.getHistory(0, 10).subscribe({
      next: h => { this.history = h; this.hasMore = h.length === 10; this.loadingHistory = false; this.cdr.markForCheck(); }
    });
  }

  get winRate(): number {
    if (!this.stats || this.stats.total === 0) return 0;
    return Math.round((this.stats.wins / this.stats.total) * 100);
  }
}
