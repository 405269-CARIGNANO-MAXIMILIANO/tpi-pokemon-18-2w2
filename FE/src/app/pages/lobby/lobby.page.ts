import { ChangeDetectionStrategy, Component, inject, signal, computed } from '@angular/core';
import { Router } from '@angular/router';

// ─── Shared components ─────────────────────────────────────
import { CardDisplayComponent } from '../../shared/components/card-display/card-display.component';

// ─── Domain models ─────────────────────────────────────────
import type { Card } from '../../shared/models/card.model';
import type { EnergyType } from '../../shared/models/energy-type.model';

// ═══════════════════════════════════════════════════════════
//  INTERFACES
// ═══════════════════════════════════════════════════════════

/** Navigation action shown in the quick‑action grid. */
export interface QuickAction {
  title: string;
  subtitle: string;
  route: string;
}

// ═══════════════════════════════════════════════════════════
//  MOCK DATA  (visual placeholder — replace with real services)
// ═══════════════════════════════════════════════════════════

const MOCK_USER = {
  username: 'Ash',
  level: 12,
  experience: 2740,
  experienceToNext: 4000,
};

const MOCK_RECENT_CARDS: Card[] = [
  {
    id: 'c1', name: 'Charizard', supertype: 'Pokémon',
    subtypes: ['Stage 2'], hp: '150', types: ['Fire'],
    rarity: 'Rare Holo', imageUrl: null, largeImageUrl: null,
    evolvesFrom: 'Charmeleon',
  },
  {
    id: 'c2', name: 'Blastoise', supertype: 'Pokémon',
    subtypes: ['Stage 2'], hp: '140', types: ['Water'],
    rarity: 'Rare Holo', imageUrl: null, largeImageUrl: null,
    evolvesFrom: 'Wartortle',
  },
  {
    id: 'c3', name: 'Pikachu', supertype: 'Pokémon',
    subtypes: ['Basic'], hp: '60', types: ['Electric'],
    rarity: 'Common', imageUrl: null, largeImageUrl: null,
    evolvesFrom: null,
  },
];

// ═══════════════════════════════════════════════════════════
//  COMPONENT
// ═══════════════════════════════════════════════════════════

@Component({
  selector: 'app-lobby-page',
  standalone: true,
  imports: [
    CardDisplayComponent,
  ],
  templateUrl: './lobby.page.html',
  styleUrl: './lobby.page.scss',
  host: { class: 'block h-full' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LobbyPage {
  private readonly router = inject(Router);

  // ─── State ───────────────────────────────────────────────

  /** Quick-action navigation tiles. */
  readonly quickActions = signal<QuickAction[]>([
    { title: 'PLAY',     subtitle: 'Find match',          route: '/battle-mode' },
    { title: 'MY DECKS', subtitle: '3 active decks',      route: '/decks' },
    { title: 'POKEDEX',  subtitle: '42 cards',            route: '/pokedex' },
    { title: 'PACKS',    subtitle: '2 packs available',   route: '/packs' },
  ]);

  readonly username = signal(MOCK_USER.username);
  readonly level = signal(MOCK_USER.level);
  readonly experience = signal(MOCK_USER.experience);
  readonly experienceToNext = signal(MOCK_USER.experienceToNext);

  readonly recentCards = signal<Card[]>(MOCK_RECENT_CARDS);
  readonly loading = signal(false);

  // ─── Derived ─────────────────────────────────────────────

  /** XP percentage toward next level. */
  readonly xpPercent = computed(() => {
    const total = this.experienceToNext();
    if (total <= 0) return 100;
    return Math.min(100, Math.round((this.experience() / total) * 100));
  });

  // ─── Helpers ─────────────────────────────────────────────

  /** Safely extract an EnergyType from a card's first type (or null). */
  cardEnergyType(card: Card): EnergyType | null {
    if (!card.types?.length) return null;
    const upper = card.types[0].toUpperCase();
    const valid: readonly EnergyType[] = [
      'FIRE', 'WATER', 'GRASS', 'ELECTRIC', 'PSYCHIC',
      'FIGHTING', 'DARKNESS', 'METAL', 'COLORLESS',
    ];
    return valid.includes(upper as EnergyType) ? (upper as EnergyType) : null;
  }

  // ─── Navigation ──────────────────────────────────────────

  onNavigate(route: string): void {
    this.router.navigate([route]);
  }
}
