import { ChangeDetectionStrategy, ChangeDetectorRef, Component, inject, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { interval, Subscription, switchMap } from 'rxjs';
import { BattleModeService } from '../../core/services/battle-mode.service';
import { MatchmakingService } from '../../core/services/matchmaking.service';
import { DeckSelectorComponent } from '../../shared/components/deck-selector/deck-selector.component';
import type { PlayerProgress } from '../../shared/models/player.model';
import type { Deck } from '../../shared/models/deck.model';
import type { BattleMode } from '../../shared/models/battle.model';
import type { RankingEntry } from '../../shared/models/ranking.model';

@Component({
  selector: 'app-battle-mode',
  standalone: true,
  imports: [CommonModule, DeckSelectorComponent],
  templateUrl: './battle-mode.page.html',
  styleUrl: './battle-mode.page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BattleModePage implements OnInit, OnDestroy {
  private readonly battleModeService = inject(BattleModeService);
  private readonly matchmaking = inject(MatchmakingService);
  private readonly router = inject(Router);
  private readonly cdr = inject(ChangeDetectorRef);

  playerProgress: PlayerProgress | null = null;
  selectedDeck: Deck | null = null;
  availableDecks: Deck[] = [];
  showDeckSelector = false;

  /** Currently highlighted mode (first click). Confirm = click again. */
  selectedMode: BattleMode | null = null;
  /** true while the match is being created, to avoid double submissions. */
  starting = false;
  /** true while queued in PvP matchmaking, waiting for an opponent. */
  searching = false;

  /** Polls matchmaking status while queued; cleared once matched or cancelled. */
  private pollSub?: Subscription;

  topRanked: RankingEntry[] = [];

  ngOnInit(): void {
    this.battleModeService.getActiveGameId().subscribe(gameId => {
      if (gameId) {
        this.router.navigate(['/battle', gameId]);
        return;
      }
      this.battleModeService.getPlayerProgress().subscribe(p => {
        this.playerProgress = p;
      });
      this.battleModeService.getTopRanked(4).subscribe(ranking => {
        this.topRanked = ranking;
      });
    });
  }

  /**
   * First click on a mode: highlights it. Second click (same mode): confirms and starts
   * the battle with the selected deck. If no deck is chosen, opens the selector.
   */
  onSelectMode(mode: BattleMode): void {
    if (!this.isModeUnlocked(mode) || this.starting) return;

    if (this.selectedMode !== mode) {
      this.selectedMode = mode;
      return;
    }

    if (!this.selectedDeck) {
      this.openDeckSelector();
      return;
    }

    this.startBattle(mode, this.selectedDeck.id);
  }

  onDeckSelected(deckId: string): void {
    this.showDeckSelector = false;
    this.selectedDeck = this.availableDecks.find(d => d.id === deckId) ?? null;
  }

  onChangeDeck(): void {
    this.openDeckSelector();
  }

  isModeSelected(mode: BattleMode): boolean {
    return this.selectedMode === mode;
  }

  isModeUnlocked(mode: BattleMode): boolean {
    if (mode === 'RANDOM') return true;
    if (mode === 'SOLO') return true;
    if (mode === 'VERSUS') return this.playerProgress?.versusModeUnlocked ?? false;
    return false;
  }

  getRequiredLevel(mode: BattleMode): number {
    if (mode === 'VERSUS') return 10;
    return 0;
  }

  private openDeckSelector(): void {
    this.battleModeService.getAvailableDecks().subscribe(decks => {
      this.availableDecks = decks;
      this.showDeckSelector = true;
    });
  }

  private startBattle(mode: BattleMode, deckId: string): void {
    if (mode === 'SOLO') {
      this.starting = true;
      this.cdr.markForCheck();
      this.battleModeService.startBattle(deckId, mode).subscribe({
        next: session => this.router.navigate(['/battle', session.gameId]),
        error: () => { this.starting = false; this.cdr.markForCheck(); }
      });
      return;
    }
    this.startMatchmaking(deckId);
  }

  private startMatchmaking(deckId: string): void {
    this.starting = true;
    this.cdr.markForCheck();
    this.matchmaking.join(deckId).subscribe({
      next: res => {
        this.starting = false;
        if (res.status === 'MATCHED' && res.gameId) {
          this.goToBattle(res.gameId);
        } else {
          this.searching = true;
          this.pollForMatch();
        }
        this.cdr.markForCheck();
      },
      error: () => { this.starting = false; this.cdr.markForCheck(); }
    });
  }

  private pollForMatch(): void {
    this.pollSub = interval(2000)
      .pipe(switchMap(() => this.matchmaking.getStatus()))
      .subscribe(res => {
        if (res.status === 'MATCHED' && res.gameId) {
          this.goToBattle(res.gameId);
        }
      });
  }

  /** Leaves the matchmaking queue (user pressed cancel on the searching overlay). */
  cancelSearch(): void {
    this.stopPolling();
    this.searching = false;
    this.selectedMode = null;
    this.matchmaking.cancel().subscribe();
  }

  private goToBattle(gameId: string): void {
    this.stopPolling();
    this.searching = false;
    this.router.navigate(['/battle', gameId]);
  }

  private stopPolling(): void {
    this.pollSub?.unsubscribe();
    this.pollSub = undefined;
  }

  ngOnDestroy(): void {
    // Leaving the screen while queued should take the player out of the queue.
    if (this.searching) {
      this.matchmaking.cancel().subscribe();
    }
    this.stopPolling();
  }
}
