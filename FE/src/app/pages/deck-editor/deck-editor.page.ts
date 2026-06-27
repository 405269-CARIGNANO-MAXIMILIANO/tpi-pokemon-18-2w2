import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnDestroy,
  OnInit,
  inject
} from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { DeckService } from '../../core/services/deck.service';
import { CardService } from '../../core/services/card.service';
import type { Card } from '../../shared/models/card.model';
import type { EnergyType } from '../../shared/models/energy-type.model';
import {
  ButtonComponent,
  CardDisplayComponent,
  ModalComponent,
  ScrollAreaComponent
} from '../../shared/components';

const ENERGY_TYPES: EnergyType[] = [
  'FIRE', 'WATER', 'GRASS', 'ELECTRIC', 'PSYCHIC',
  'FIGHTING', 'DARKNESS', 'METAL', 'COLORLESS'
];

const SUPERTYPES = ['Pokémon', 'Trainer', 'Energy'] as const;
type Supertype = typeof SUPERTYPES[number];

const ENERGY_TYPE_TO_API: Partial<Record<EnergyType, string>> = {
  ELECTRIC: 'Lightning',
};

const ENERGY_ICONS: Record<EnergyType, string> = {
  FIRE:      '/icons/energy/fire.svg',
  WATER:     '/icons/energy/water.svg',
  GRASS:     '/icons/energy/grass.svg',
  ELECTRIC:  '/icons/energy/electric.svg',
  PSYCHIC:   '/icons/energy/psychic.svg',
  FIGHTING:  '/icons/energy/fighting.svg',
  DARKNESS:  '/icons/energy/dark.svg',
  METAL:     '/icons/energy/steel.svg',
  COLORLESS: '/icons/energy/normal.svg',
};

interface DeckSlot { card: Card; count: number; }
interface TypeBar { type: string; count: number; pct: number; }

@Component({
  selector: 'app-deck-editor-page',
  standalone: true,
  imports: [ButtonComponent, CardDisplayComponent, ModalComponent, ScrollAreaComponent],
  templateUrl: './deck-editor.page.html',
  styleUrl: './deck-editor.page.css',
  host: { class: 'flex flex-col h-full' },
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckEditorPage implements OnInit, OnDestroy {
  private readonly deckService = inject(DeckService);
  private readonly cardService = inject(CardService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly cdr = inject(ChangeDetectorRef);

  readonly energyTypes = ENERGY_TYPES;
  readonly supertypes = SUPERTYPES;

  deckId: string | null = null;
  deckName = '';
  deckCards = new Map<string, DeckSlot>();
  catalogCards: Card[] = [];
  selectedEnergyType: EnergyType | null = null;
  selectedSupertype: Supertype | null = null;
  loadingCatalog = true;
  saving = false;
  validationErrors: string[] = [];
  showValidationModal = false;
  catalogPage = 0;
  readonly catalogPageSize = 18;

  private collectionCards: Card[] = [];
  private searchTerm = '';
  private readonly subs = new Subscription();

  ngOnInit(): void {
    this.deckId = this.route.snapshot.params['id'] ?? null;

    this.subs.add(
      this.cardService.getMyCollection().subscribe({
        next: cards => {
          this.collectionCards = cards;
          this.applyFilters();
          this.loadingCatalog = false;
          if (this.deckId) this.loadExistingDeck();
          this.cdr.markForCheck();
        },
        error: () => {
          this.loadingCatalog = false;
          this.cdr.markForCheck();
        }
      })
    );
  }

  ngOnDestroy(): void { this.subs.unsubscribe(); }

  private loadExistingDeck(): void {
    this.subs.add(
      this.deckService.getDeck(this.deckId!).subscribe({
        next: deck => {
          this.deckName = deck.name;
          const cardMap = new Map(this.collectionCards.map(c => [c.id, c]));
          const ids: string[] = (deck as any).cardIds ?? [];
          const counts = new Map<string, number>();
          for (const id of ids) counts.set(id, (counts.get(id) ?? 0) + 1);
          counts.forEach((count, id) => {
            const card = cardMap.get(id);
            if (card) this.deckCards.set(id, { card, count });
          });
          this.cdr.markForCheck();
        }
      })
    );
  }

  private applyFilters(): void {
    let filtered = this.collectionCards;
    if (this.searchTerm) {
      const term = this.searchTerm.toLowerCase();
      filtered = filtered.filter(c => c.name.toLowerCase().includes(term));
    }
    if (this.selectedSupertype) {
      filtered = filtered.filter(c => c.supertype === this.selectedSupertype);
    }
    if (this.selectedEnergyType) {
      const apiType = (ENERGY_TYPE_TO_API[this.selectedEnergyType] ?? this.selectedEnergyType).toLowerCase();
      filtered = filtered.filter(c => c.types?.some(t => t.toLowerCase() === apiType));
    }
    this.catalogCards = filtered;
    this.catalogPage = 0;
  }

  get paginatedCatalog(): Card[] {
    const start = this.catalogPage * this.catalogPageSize;
    return this.catalogCards.slice(start, start + this.catalogPageSize);
  }

  get catalogTotalPages(): number {
    return Math.ceil(this.catalogCards.length / this.catalogPageSize);
  }

  get catalogPages(): number[] {
    return Array.from({ length: this.catalogTotalPages }, (_, i) => i);
  }

  goToCatalogPage(page: number): void {
    this.catalogPage = page;
    this.cdr.markForCheck();
  }

  onSearch(term: string): void {
    this.searchTerm = term;
    this.applyFilters();
    this.cdr.markForCheck();
  }

  selectSupertype(type: Supertype): void {
    this.selectedSupertype = this.selectedSupertype === type ? null : type;
    if (this.selectedSupertype !== 'Pokémon') this.selectedEnergyType = null;
    this.applyFilters();
    this.cdr.markForCheck();
  }

  selectEnergyType(type: EnergyType | null): void {
    this.selectedEnergyType = type;
    this.applyFilters();
    this.cdr.markForCheck();
  }

  addCard(card: Card): void {
    if (this.cardCount >= 60) return;
    const existing = this.deckCards.get(card.id);
    if (existing && existing.count >= 4) return;
    this.deckCards.set(card.id, { card, count: (existing?.count ?? 0) + 1 });
    this.cdr.markForCheck();
  }

  removeCard(cardId: string): void {
    const existing = this.deckCards.get(cardId);
    if (!existing) return;
    if (existing.count > 1) {
      this.deckCards.set(cardId, { ...existing, count: existing.count - 1 });
    } else {
      this.deckCards.delete(cardId);
    }
    this.cdr.markForCheck();
  }

  get cardCount(): number {
    let total = 0;
    for (const slot of this.deckCards.values()) total += slot.count;
    return total;
  }

  get deckSlots(): DeckSlot[] {
    return Array.from(this.deckCards.values());
  }

  get typeDistribution(): TypeBar[] {
    const map: Record<string, number> = {};
    for (const { card, count } of this.deckCards.values()) {
      const type = card.types?.[0]?.toUpperCase() ?? 'COLORLESS';
      map[type] = (map[type] ?? 0) + count;
    }
    const total = this.cardCount;
    return Object.entries(map).map(([type, count]) => ({
      type, count, pct: total > 0 ? Math.round((count / total) * 100) : 0
    }));
  }

  typeIcon(type: EnergyType): string {
    return ENERGY_ICONS[type];
  }

  typeColor(type: string): string {
    const colors: Record<string, string> = {
      'ELECTRIC': '#FBBF24', 'FIRE': '#F97316', 'WATER': '#3B82F6',
      'GRASS': '#22C55E', 'PSYCHIC': '#EC4899', 'FIGHTING': '#D97706',
      'DARKNESS': '#374151', 'METAL': '#9CA3AF', 'COLORLESS': '#8B5CF6',
    };
    return colors[type] ?? '#9CA3AF';
  }

  save(): void {
    if (!this.deckName.trim()) {
      this.validationErrors = ['Deck name is required.'];
      this.showValidationModal = true;
      return;
    }

    const cardIds = Array.from(this.deckCards.entries())
      .flatMap(([id, slot]) => Array<string>(slot.count).fill(id));

    this.saving = true;
    this.cdr.markForCheck();

    const dto = { name: this.deckName, cardIds };
    const save$ = this.deckId
      ? this.deckService.updateDeck(this.deckId, dto)
      : this.deckService.createDeck(dto);

    save$.subscribe({
      next: () => {
        this.router.navigate(['/decks']);
      },
      error: (err: HttpErrorResponse) => {
        this.saving = false;
        this.validationErrors = [
          err.status === 409
            ? 'A deck with that name already exists.'
            : err.error?.message ?? 'Failed to save deck. Please try again.'
        ];
        this.showValidationModal = true;
        this.cdr.markForCheck();
      }
    });
  }

  closeValidationModal(): void {
    this.showValidationModal = false;
    this.cdr.markForCheck();
  }
}
