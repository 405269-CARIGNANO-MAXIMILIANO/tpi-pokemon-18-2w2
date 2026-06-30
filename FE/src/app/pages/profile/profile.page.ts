import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnDestroy,
  OnInit,
  inject
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { forkJoin, of, Subscription } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { PlayerService } from '../../core/services/player.service';
import { LogService } from '../../core/services/log.service';
import type { Player, PlayerProgress } from '../../shared/models/player.model';
import { AvatarComponent, ModalComponent } from '../../shared/components';

@Component({
  selector: 'app-profile-page',
  standalone: true,
  imports: [AvatarComponent, ModalComponent, FormsModule],
  templateUrl: './profile.page.html',
  styleUrl: './profile.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ProfilePage implements OnInit, OnDestroy {
  private readonly playerService = inject(PlayerService);
  private readonly router = inject(Router);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly log = inject(LogService);

  player: Player | null = null;
  progress: PlayerProgress | null = null;
  loading = true;

  private creditsSub?: Subscription;

  editing = false;
  saving = false;
  editForm = { username: '', email: '', avatarUrl: '' };

  showDeleteModal = false;
  deleteConfirm = '';
  deleting = false;

  ngOnInit(): void {
    this.creditsSub = this.playerService.creditsUpdate$.subscribe(credits => {
      if (this.player) {
        this.player = { ...this.player, credits };
        this.cdr.markForCheck();
      }
    });

    forkJoin({
      player: this.playerService.getFreshMe(),
      progress: this.playerService.getProgress().pipe(catchError(() => of(null)))
    }).subscribe({
      next: ({ player, progress }) => {
        this.player = player;
        this.progress = progress;
        this.log.debug('ProfilePage', 'Nivel del jugador:', progress?.level ?? 'no disponible');
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => { this.loading = false; this.cdr.markForCheck(); }
    });
  }

  ngOnDestroy(): void {
    this.creditsSub?.unsubscribe();
  }

  startEdit(): void {
    if (!this.player) return;
    this.editForm = {
      username: this.player.username,
      email: this.player.email,
      avatarUrl: this.player.avatarUrl ?? ''
    };
    this.editing = true;
    this.cdr.markForCheck();
  }

  cancelEdit(): void {
    this.editing = false;
    this.cdr.markForCheck();
  }

  saveEdit(): void {
    if (!this.editForm.username.trim() || !this.editForm.email.trim()) return;
    this.saving = true;
    this.cdr.markForCheck();
    this.playerService.updateMe({
      username: this.editForm.username,
      email: this.editForm.email,
      avatarUrl: this.editForm.avatarUrl
    }).subscribe({
      next: updated => {
        this.player = updated;
        this.editing = false;
        this.saving = false;
        this.cdr.markForCheck();
      },
      error: () => { this.saving = false; this.cdr.markForCheck(); }
    });
  }

  openDeleteModal(): void {
    this.deleteConfirm = '';
    this.showDeleteModal = true;
    this.cdr.markForCheck();
  }

  closeDeleteModal(): void {
    this.showDeleteModal = false;
    this.cdr.markForCheck();
  }

  get canConfirmDelete(): boolean {
    return this.deleteConfirm === this.player?.username;
  }

  deleteAccount(): void {
    if (!this.canConfirmDelete) return;
    this.deleting = true;
    this.cdr.markForCheck();
    this.playerService.deleteMe().subscribe({
      next: () => this.router.navigate(['/login']),
      error: () => { this.deleting = false; this.cdr.markForCheck(); }
    });
  }

  rankColor(rankName: string): string {
    const map: Record<string, string> = {
      'Bronze':   '#cd7f32',
      'Silver':   '#9ea3b0',
      'Gold':     '#f8c52c',
      'Platinum': '#00b4d8',
      'Diamond':  '#00e3b4',
    };
    return map[rankName] ?? '#9ea3b0';
  }

  rankGradient(rankName: string): string {
    const map: Record<string, string> = {
      'Bronze':   'linear-gradient(135deg, #7c4a1e, #cd7f32, #e8a85a)',
      'Silver':   'linear-gradient(135deg, #5a5f6e, #9ea3b0, #d0d4de)',
      'Gold':     'linear-gradient(135deg, #b8860b, #f8c52c, #ffe88a)',
      'Platinum': 'linear-gradient(135deg, #006080, #00b4d8, #7dd8f0)',
      'Diamond':  'linear-gradient(135deg, #008c6e, #00e3b4, #80fff0)',
    };
    return map[rankName] ?? 'linear-gradient(135deg, #5a5f6e, #9ea3b0)';
  }

  rankMascotUrl(rankName: string): string {
    const map: Record<string, string> = {
      'Bronze':   'magikarp',
      'Silver':   'pikachu',
      'Gold':     'arcanine',
      'Platinum': 'dragonite',
      'Diamond':  'mewtwo',
    };
    const name = map[rankName] ?? 'eevee';
    return `https://play.pokemonshowdown.com/sprites/ani/${name}.gif`;
  }

  readonly badges = [
    { name: 'Boulder', url: '/icons/badges/boulder.png' },
    { name: 'Cascade', url: '/icons/badges/cascade.png' },
    { name: 'Thunder', url: '/icons/badges/thunder.png' },
    { name: 'Rainbow', url: '/icons/badges/rainbow.png' },
    { name: 'Earth',   url: '/icons/badges/earth.png'   },
  ];

  private readonly rankOrder = ['Bronze', 'Silver', 'Gold', 'Platinum', 'Diamond'];

  get currentRankIndex(): number {
    return this.rankOrder.indexOf(this.player?.rankName ?? '');
  }

  badgeState(i: number): 'earned' | 'current' | 'locked' {
    if (i < this.currentRankIndex) return 'earned';
    if (i === this.currentRankIndex) return 'current';
    return 'locked';
  }

  get xpPercent(): number {
    if (!this.progress || this.progress.experienceToNext === 0) return 0;
    return Math.round((this.progress.experience / this.progress.experienceToNext) * 100);
  }

  get rankEloPercent(): number {
    if (!this.player) return 0;
    const elo = this.player.elo;
    if (elo >= 2000) return 100;
    if (elo >= 1500) return Math.round((elo - 1500) / 500 * 100);
    if (elo >= 1000) return Math.round((elo - 1000) / 500 * 100);
    if (elo >= 500)  return Math.round((elo - 500)  / 500 * 100);
    return Math.round(elo / 500 * 100);
  }
}
