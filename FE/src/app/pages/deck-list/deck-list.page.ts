import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnInit,
  inject
} from '@angular/core';
import { Router } from '@angular/router';
import { DeckService } from '../../core/services/deck.service';
import type { Deck } from '../../shared/models/deck.model';
import {
  ButtonComponent,
  ModalComponent,
  PageLayoutComponent
} from '../../shared/components';

@Component({
  selector: 'app-deck-list-page',
  standalone: true,
  imports: [ButtonComponent, ModalComponent, PageLayoutComponent],
  templateUrl: './deck-list.page.html',
  styleUrl: './deck-list.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckListPage implements OnInit {
  private readonly deckService = inject(DeckService);
  private readonly router = inject(Router);
  private readonly cdr = inject(ChangeDetectorRef);

  decks: Deck[] = [];
  loading = true;
  deckToDelete: Deck | null = null;
  deleting = false;

  ngOnInit(): void {
    this.deckService.getDecks().subscribe({
      next: decks => {
        this.decks = decks;
        this.loading = false;
        this.cdr.markForCheck();
      }
    });
  }

  get bestDeck(): Deck | null {
    if (this.decks.length === 0) return null;
    return this.decks.reduce((best, deck) =>
      this.winRate(deck) > this.winRate(best) ? deck : best
    );
  }

  winRate(deck: Deck): number {
    const total = (deck.wins ?? 0) + (deck.losses ?? 0);
    return total > 0 ? Math.round(((deck.wins ?? 0) / total) * 100) : 0;
  }

  primaryType(deck: Deck): string {
    if (!deck.cards?.length) return 'COLORLESS';
    const counts: Record<string, number> = {};
    for (const { card, count } of deck.cards) {
      const type = card.types?.[0]?.toUpperCase() ?? 'COLORLESS';
      counts[type] = (counts[type] ?? 0) + count;
    }
    return Object.entries(counts).sort((a, b) => b[1] - a[1])[0]?.[0] ?? 'COLORLESS';
  }

  deckBgColor(deck: Deck): string {
    const colors: Record<string, string> = {
      'ELECTRIC': '#fef9c3', 'FIRE': '#fee2e2', 'WATER': '#dbeafe',
      'GRASS': '#dcfce7', 'PSYCHIC': '#f3e8ff', 'FIGHTING': '#fef3c7',
      'DARKNESS': '#f1f5f9', 'METAL': '#f1f5f9', 'COLORLESS': '#f9fafb',
    };
    return colors[this.primaryType(deck)] ?? '#f9fafb';
  }

  deckBorderColor(deck: Deck): string {
    const colors: Record<string, string> = {
      'ELECTRIC': '#f5c518', 'FIRE': '#f97316', 'WATER': '#3b82f6',
      'GRASS': '#22c55e', 'PSYCHIC': '#a855f7', 'FIGHTING': '#d97706',
      'DARKNESS': '#374151', 'METAL': '#9ca3af', 'COLORLESS': '#6b7280',
    };
    return colors[this.primaryType(deck)] ?? '#232323';
  }

  previewCards(deck: Deck): string[] {
    if (!deck.cards?.length) return [];
    return deck.cards
      .filter(slot => !!slot.card.imageUrl)
      .slice(0, 3)
      .map(slot => slot.card.imageUrl!);
  }

  goToNew(): void { this.router.navigate(['/decks/new']); }
  goToEdit(id: string): void { this.router.navigate(['/decks', id, 'edit']); }

  confirmDelete(deck: Deck): void {
    this.deckToDelete = deck;
    this.cdr.markForCheck();
  }

  cancelDelete(): void {
    this.deckToDelete = null;
    this.cdr.markForCheck();
  }

  deleteDeck(): void {
    if (!this.deckToDelete) return;
    this.deleting = true;
    const id = this.deckToDelete.id;
    this.deckService.deleteDeck(id).subscribe({
      next: () => {
        this.decks = this.decks.filter(d => d.id !== id);
        this.deckToDelete = null;
        this.deleting = false;
        this.cdr.markForCheck();
      }
    });
  }
}
