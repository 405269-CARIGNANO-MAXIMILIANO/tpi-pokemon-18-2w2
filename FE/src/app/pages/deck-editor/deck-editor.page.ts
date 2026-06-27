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
import { DeckService } from '../../core/services/deck.service';
import { PlayerService } from '../../core/services/player.service';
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
  private readonly playerService = inject(PlayerService);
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
  nameTouched = false;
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
    this.playerService.getMyCards().subscribe({
      next: cards => {
        this.collectionCards = cards
          .filter(pc => pc.card !== null)
          .map(pc => pc.card as Card);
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

  // ── Validation counters (visual only, backend is source of truth) ─────────

  get validCardCount(): boolean { return this.cardCount === 60; }

  get validCopies(): boolean {
    for (const slot of this.deckCards.values()) {
      if (this.isBasicEnergy(slot.card)) continue;
      if (slot.count > 4) return false;
    }
    return true;
  }

  get validEnergyTypes(): boolean {
    const types = new Set<string>();
    for (const { card } of this.deckCards.values()) {
      if (card.supertype?.toLowerCase() === 'energy' && card.types) {
        card.types.forEach(t => types.add(t.toLowerCase()));
      }
    }
    return types.size <= 3;
  }

  get energyTypeCount(): number {
    const types = new Set<string>();
    for (const { card } of this.deckCards.values()) {
      if (card.supertype?.toLowerCase() === 'energy' && card.types) {
        card.types.forEach(t => types.add(t.toLowerCase()));
      }
    }
    return types.size;
  }

  get validHasBasicPokemon(): boolean {
    for (const { card } of this.deckCards.values()) {
      if (card.supertype?.toLowerCase() === 'pokémon' &&
          card.subtypes?.some(s => s.toLowerCase() === 'basic')) return true;
    }
    return false;
  }

  get aceSpecCount(): number {
    let count = 0;
    for (const { card, count: copies } of this.deckCards.values()) {
      if (card.rarity?.toLowerCase() === 'ace spec') count += copies;
    }
    return count;
  }

  get validAceSpec(): boolean { return this.aceSpecCount <= 1; }

  private isBasicEnergy(card: Card): boolean {
    return card.subtypes?.some(s => s.toLowerCase() === 'basic energy') ?? false;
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

  onNameInput(value: string): void {
    this.deckName = value;
    this.nameTouched = true;
    this.cdr.markForCheck();
  }

  save(): void {
    if (!this.deckName.trim()) {
      this.nameTouched = true;
      this.cdr.markForCheck();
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
      error: (err) => {
        this.saving = false;
        const body = err?.error;
        if (err?.status === 422 && body?.issues?.length) {
          this.validationErrors = body.issues.map((i: any) => i.message);
        } else if (body?.message) {
          this.validationErrors = [body.message];
        } else {
          this.validationErrors = ['An unexpected error occurred. Please try again.'];
        }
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