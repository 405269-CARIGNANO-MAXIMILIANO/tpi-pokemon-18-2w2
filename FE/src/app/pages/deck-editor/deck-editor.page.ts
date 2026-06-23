import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnDestroy,
  OnInit,
  inject
} from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Subject, Subscription, of } from 'rxjs';
import { debounceTime, switchMap, catchError } from 'rxjs/operators';
import { DeckService } from '../../core/services/deck.service';
import { CardService } from '../../core/services/card.service';
import type { Card } from '../../shared/models/card.model';
import type { EnergyType } from '../../shared/models/energy-type.model';
import {
  ButtonComponent,
  CardDisplayComponent,
  ModalComponent,
  PageLayoutComponent
} from '../../shared/components';

const ENERGY_TYPES: EnergyType[] = [
  'FIRE', 'WATER', 'GRASS', 'ELECTRIC', 'PSYCHIC',
  'FIGHTING', 'DARKNESS', 'METAL', 'COLORLESS'
];

interface DeckSlot { card: Card; count: number; }
interface TypeBar { type: string; count: number; pct: number; }

@Component({
  selector: 'app-deck-editor-page',
  standalone: true,
  imports: [ButtonComponent, CardDisplayComponent, ModalComponent, PageLayoutComponent],
  templateUrl: './deck-editor.page.html',
  styleUrl: './deck-editor.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckEditorPage implements OnInit, OnDestroy {
  private readonly deckService = inject(DeckService);
  private readonly cardService = inject(CardService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly cdr = inject(ChangeDetectorRef);

  readonly energyTypes = ENERGY_TYPES;

  deckId: string | null = null;
  deckName = '';
  deckCards = new Map<string, DeckSlot>();
  catalogCards: Card[] = [];
  selectedEnergyType: EnergyType | null = null;
  loadingCatalog = true;
  saving = false;
  validationErrors: string[] = [];
  showValidationModal = false;

  private readonly search$ = new Subject<string>();
  private readonly subs = new Subscription();

  ngOnInit(): void {
    this.deckId = this.route.snapshot.params['id'] ?? null;

    this.subs.add(
      this.search$.pipe(
        debounceTime(300),
        switchMap(term => {
          this.loadingCatalog = true;
          this.cdr.markForCheck();
          return this.cardService.getCards({
            search: term || undefined,
            energyType: this.selectedEnergyType ?? undefined
          }).pipe(
            catchError(() => { this.loadingCatalog = false; this.cdr.markForCheck(); return of([]); })
          );
        })
      ).subscribe({
        next: cards => { this.catalogCards = cards; this.loadingCatalog = false; this.cdr.markForCheck(); }
      })
    );

    this.search$.next('');

    if (this.deckId) {
      this.deckService.getDeck(this.deckId).subscribe({
        next: deck => {
          this.deckName = deck.name;
          if (deck.cards) {
            for (const slot of deck.cards) {
              this.deckCards.set(slot.card.id, { card: slot.card, count: slot.count });
            }
          }
          this.cdr.markForCheck();
        }
      });
    }
  }

  ngOnDestroy(): void { this.subs.unsubscribe(); }

  onSearch(term: string): void { this.search$.next(term); }

  selectEnergyType(type: EnergyType): void {
    this.selectedEnergyType = this.selectedEnergyType === type ? null : type;
    this.search$.next('');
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
      next: result => {
        if (!result.valid && result.issues?.length) {
          this.validationErrors = result.issues.map(i => i.message);
          this.showValidationModal = true;
          this.saving = false;
          this.cdr.markForCheck();
          return;
        }
        this.router.navigate(['/decks']);
      },
      error: () => { this.saving = false; this.cdr.markForCheck(); }
    });
  }

  closeValidationModal(): void {
    this.showValidationModal = false;
    this.cdr.markForCheck();
  }
}
