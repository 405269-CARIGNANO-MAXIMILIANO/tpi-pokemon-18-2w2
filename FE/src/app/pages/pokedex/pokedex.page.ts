import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  inject,
  OnDestroy,
  OnInit
} from '@angular/core';
import { Subject, takeUntil } from 'rxjs';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { CardService } from '../../core/services/card.service';
import { PackService } from '../../core/services/pack.service';
import { Card } from '../../shared/models/card.model';
import { EnergyType } from '../../shared/models/energy-type.model';
import {
  InputComponent,
  SkeletonComponent,
  CardDisplayComponent,
} from '../../shared/components/index';

const PAGE_SIZE = 21;

const SUPERTYPES = ['Pokémon', 'Trainer', 'Energy'] as const;
type Supertype = typeof SUPERTYPES[number];

const ENERGY_TYPE_TO_API: Partial<Record<EnergyType, string>> = {
  ELECTRIC: 'Lightning',
};

const ENERGY_TABS: { label: string; value: EnergyType | null; icon: string | null }[] = [
  { label: 'All',       value: null,        icon: null },
  { label: 'Fire',      value: 'FIRE',      icon: '/icons/energy/fire.svg' },
  { label: 'Water',     value: 'WATER',     icon: '/icons/energy/water.svg' },
  { label: 'Grass',     value: 'GRASS',     icon: '/icons/energy/grass.svg' },
  { label: 'Electric',  value: 'ELECTRIC',  icon: '/icons/energy/electric.svg' },
  { label: 'Psychic',   value: 'PSYCHIC',   icon: '/icons/energy/psychic.svg' },
  { label: 'Fighting',  value: 'FIGHTING',  icon: '/icons/energy/fighting.svg' },
  { label: 'Darkness',  value: 'DARKNESS',  icon: '/icons/energy/dark.svg' },
  { label: 'Metal',     value: 'METAL',     icon: '/icons/energy/steel.svg' },
  { label: 'Colorless', value: 'COLORLESS', icon: '/icons/energy/normal.svg' },
];

@Component({
  selector: 'app-pokedex-page',
  standalone: true,
  imports: [InputComponent, SkeletonComponent, CardDisplayComponent],
  templateUrl: './pokedex.page.html',
  styleUrl: './pokedex.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class PokedexPage implements OnInit, OnDestroy {
  private readonly cardService = inject(CardService);
  private readonly packService = inject(PackService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroy$ = new Subject<void>();
  private readonly search$ = new Subject<string>();

  readonly energyTabs = ENERGY_TABS;
  readonly supertypes = SUPERTYPES;

  private collection: Card[] = [];
  filtered: Card[] = [];
  page = 0;
  loading = true;
  newCardIds = new Set<string>();
  selectedEnergy: EnergyType | null = null;
  selectedSupertype: Supertype | null = null;
  private searchTerm = '';

  get pageCards(): Card[] {
    const start = this.page * PAGE_SIZE;
    return this.filtered.slice(start, start + PAGE_SIZE);
  }

  get totalPages(): number {
    return Math.ceil(this.filtered.length / PAGE_SIZE);
  }

  ngOnInit(): void {
    this.search$.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      takeUntil(this.destroy$)
    ).subscribe(term => {
      this.searchTerm = term;
      this.page = 0;
      this.applyFilters();
    });

    const loadHistory = () => this.packService.getHistory().pipe(takeUntil(this.destroy$)).subscribe({
      next: history => {
        const latest = history[0];
        this.newCardIds = latest ? new Set(latest.cardsObtained.map(c => c.id)) : new Set();
        this.cdr.markForCheck();
      },
      error: () => {}
    });

    loadHistory();

    this.packService.packOpened$.pipe(takeUntil(this.destroy$)).subscribe(() => loadHistory());

    this.cardService.getMyCollection().pipe(takeUntil(this.destroy$)).subscribe({
      next: cards => {
        this.collection = cards;
        this.applyFilters();
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.cdr.markForCheck();
      }
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  onSearch(value: string): void {
    this.search$.next(value);
  }

  selectSupertype(type: Supertype): void {
    this.selectedSupertype = this.selectedSupertype === type ? null : type;
    if (this.selectedSupertype !== 'Pokémon') this.selectedEnergy = null;
    this.page = 0;
    this.applyFilters();
  }

  selectEnergy(type: EnergyType | null): void {
    if (this.selectedEnergy === type) return;
    this.selectedEnergy = type;
    this.page = 0;
    this.applyFilters();
  }

  prevPage(): void {
    if (this.page === 0) return;
    this.page--;
    this.cdr.markForCheck();
  }

  nextPage(): void {
    if (this.page >= this.totalPages - 1) return;
    this.page++;
    this.cdr.markForCheck();
  }

  supertypeClass(type: Supertype): string {
    return this.selectedSupertype === type
      ? 'px-3 py-1 text-xs font-bold font-inter border-2 border-[#232323] rounded-xs bg-[#232323] text-white transition-colors'
      : 'px-3 py-1 text-xs font-bold font-inter border-2 border-[#232323] rounded-xs bg-white text-[#232323] transition-colors';
  }

  tabClass(value: EnergyType | null): string {
    const base = 'flex-shrink-0 inline-flex items-center px-3 py-2 text-xs font-bold font-inter border-r-2 border-[#232323] transition-colors whitespace-nowrap';
    const state = this.selectedEnergy === value
      ? 'bg-[#232323] text-white'
      : 'bg-white text-[#232323]';
    return `${base} ${state}`;
  }

  private applyFilters(): void {
    let result = this.collection;

    if (this.searchTerm) {
      const term = this.searchTerm.toLowerCase();
      result = result.filter(c => c.name.toLowerCase().includes(term));
    }

    if (this.selectedSupertype) {
      result = result.filter(c => c.supertype === this.selectedSupertype);
    }

    if (this.selectedEnergy) {
      const apiType = (ENERGY_TYPE_TO_API[this.selectedEnergy] ?? this.selectedEnergy).toLowerCase();
      result = result.filter(c => c.types?.some(t => t.toLowerCase() === apiType));
    }

    this.filtered = result;
    this.cdr.markForCheck();
  }
}
