import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnInit,
  inject
} from '@angular/core';
import { Router } from '@angular/router';
import { DeckService } from '../../core/services/deck.service';
import { CardService } from '../../core/services/card.service';
import type { Deck, DeckCard } from '../../shared/models/deck.model';
import type { Card } from '../../shared/models/card.model';
import {
  ButtonComponent,
  ModalComponent,
  ScrollAreaComponent
} from '../../shared/components';

@Component({
  selector: 'app-deck-list-page',
  standalone: true,
  imports: [ButtonComponent, ModalComponent, ScrollAreaComponent],
  templateUrl: './deck-list.page.html',
  styleUrl: './deck-list.page.css',
  host: { class: 'flex flex-col h-full' },
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckListPage implements OnInit {
  private readonly deckService = inject(DeckService);
  private readonly cardService = inject(CardService);
  private readonly router = inject(Router);
  private readonly cdr = inject(ChangeDetectorRef);

  decks: Deck[] = [];
  loading = true;
  deckToDelete: Deck | null = null;
  deleting = false;
  selectedType: string | null = null;
  currentPage = 0;
  readonly pageSize = 6;

  private cardMap = new Map<string, Card>();

  ngOnInit(): void {
    this.deckService.getDecks().subscribe({
      next: decks => {
        this.decks = decks.map(deck => this.enrichDeck(deck));
        this.loading = false;
        this.cdr.markForCheck();

        this.cardService.getCards({ size: 250 }).subscribe({
          next: cards => {
            cards.forEach(c => this.cardMap.set(c.id, c));
            this.decks = this.decks.map(deck => this.enrichDeck(deck));
            this.cdr.markForCheck();
          }
        });
      },
      error: () => { this.loading = false; this.cdr.markForCheck(); }
    });
  }

  private enrichDeck(deck: Deck): Deck {
    if (!deck.cardIds?.length) return deck;
    const counts = new Map<string, number>();
    for (const id of deck.cardIds) counts.set(id, (counts.get(id) ?? 0) + 1);
    const cards: DeckCard[] = [];
    counts.forEach((count, id) => {
      const card = this.cardMap.get(id);
      if (card) cards.push({ card, count });
    });
    return { ...deck, cards };
  }

  get bestDeck(): Deck | null {
    if (this.decks.length === 0) return null;
    return this.decks.reduce((best, deck) =>
      deck.cardCount > best.cardCount ? deck : best
    );
  }

  completion(deck: Deck): number {
    return Math.min(Math.round((deck.cardCount / 60) * 100), 100);
  }

  typeMascotUrl(deck: Deck): string {
    const mascots: Record<string, string> = {
      'FIRE':      'charizard',
      'WATER':     'blastoise',
      'GRASS':     'venusaur',
      'ELECTRIC':  'pikachu',
      'PSYCHIC':   'mewtwo',
      'FIGHTING':  'machamp',
      'DARKNESS':  'gengar',
      'METAL':     'scizor',
      'COLORLESS': 'eevee',
    };
    const name = mascots[this.primaryType(deck)] ?? 'eevee';
    return `https://play.pokemonshowdown.com/sprites/ani/${name}.gif`;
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

  get availableTypes(): string[] {
    const types = new Set(this.decks.map(d => this.primaryType(d)));
    return Array.from(types).sort();
  }

  get filteredDecks(): Deck[] {
    if (!this.selectedType) return this.decks;
    return this.decks.filter(d => this.primaryType(d) === this.selectedType);
  }

  get paginatedDecks(): Deck[] {
    const start = this.currentPage * this.pageSize;
    return this.filteredDecks.slice(start, start + this.pageSize);
  }

  get totalPages(): number {
    return Math.ceil(this.filteredDecks.length / this.pageSize);
  }

  get pages(): number[] {
    return Array.from({ length: this.totalPages }, (_, i) => i);
  }

  selectType(type: string | null): void {
    this.selectedType = type;
    this.currentPage = 0;
    this.cdr.markForCheck();
  }

  goToPage(page: number): void {
    this.currentPage = page;
    this.cdr.markForCheck();
  }

  typeIcon(type: string): string | null {
    const icons: Record<string, string> = {
      'FIRE':      '/icons/energy/fire.svg',
      'WATER':     '/icons/energy/water.svg',
      'GRASS':     '/icons/energy/grass.svg',
      'ELECTRIC':  '/icons/energy/electric.svg',
      'PSYCHIC':   '/icons/energy/psychic.svg',
      'FIGHTING':  '/icons/energy/fighting.svg',
      'DARKNESS':  '/icons/energy/dark.svg',
      'METAL':     '/icons/energy/steel.svg',
      'COLORLESS': '/icons/energy/normal.svg',
    };
    return icons[type] ?? null;
  }

  typeColor(type: string): string {
    const colors: Record<string, string> = {
      'ELECTRIC': '#f5c518', 'FIRE': '#f97316', 'WATER': '#3b82f6',
      'GRASS': '#22c55e', 'PSYCHIC': '#a855f7', 'FIGHTING': '#d97706',
      'DARKNESS': '#374151', 'METAL': '#9ca3af', 'COLORLESS': '#6b7280',
    };
    return colors[type] ?? '#6b7280';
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
