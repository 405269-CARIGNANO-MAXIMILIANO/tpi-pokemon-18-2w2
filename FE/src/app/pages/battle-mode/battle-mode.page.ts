import { ChangeDetectionStrategy, Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { BattleModeService } from '../../core/services/battle-mode.service';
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
export class BattleModePage implements OnInit {
  private readonly battleModeService = inject(BattleModeService);
  private readonly router = inject(Router);

  playerProgress: PlayerProgress | null = null;
  selectedDeck: Deck | null = null;
  availableDecks: Deck[] = [];
  showDeckSelector = false;

  /** Currently highlighted mode (first click). Confirm = click again. */
  selectedMode: BattleMode | null = null;
  /** true while the match is being created, to avoid double submissions. */
  starting = false;

  topRanked: RankingEntry[] = [];

  ngOnInit(): void {
    this.battleModeService.getPlayerProgress().subscribe(p => {
      this.playerProgress = p;
    });
    this.battleModeService.getTopRanked(4).subscribe(ranking => {
      this.topRanked = ranking;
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
    if (mode === 'SOLO') return this.playerProgress?.soloModeUnlocked ?? false;
    if (mode === 'VERSUS') return this.playerProgress?.versusModeUnlocked ?? false;
    return false;
  }

  getRequiredLevel(mode: BattleMode): number {
    if (mode === 'SOLO') return 3;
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
    this.starting = true;
    this.battleModeService.startBattle(deckId, mode).subscribe({
      next: session => this.router.navigate(['/battle', session.gameId]),
      error: () => { this.starting = false; }
    });
  }
}
