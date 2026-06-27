import { ChangeDetectionStrategy, Component, inject, signal, computed } from '@angular/core';
import { Router } from '@angular/router';

// ─── Shared components ─────────────────────────────────────
import { ButtonComponent } from '../../shared/components/button/button.component';
import { AvatarComponent } from '../../shared/components/avatar/avatar.component';
import { BadgeComponent } from '../../shared/components/badge/badge.component';
import { CardDisplayComponent } from '../../shared/components/card-display/card-display.component';
import { ScrollAreaComponent } from '../../shared/components/scroll-area/scroll-area.component';
import { LoadingSpinnerComponent } from '../../shared/components/loading-spinner/loading-spinner.component';

// ─── Domain models ─────────────────────────────────────────
import type { Card } from '../../shared/models/card.model';
import type { PendingPack, PackType } from '../../shared/models/pack.model';
import type { EnergyType } from '../../shared/models/energy-type.model';

// ═══════════════════════════════════════════════════════════
//  INTERFACES
// ═══════════════════════════════════════════════════════════

/** A mission / quest with tracked progress. */
export interface Mission {
  id: string;
  title: string;
  description: string;
  progress: number;
  maxProgress: number;
  status: 'active' | 'completed' | 'locked';
  rewardLabel: string;
}

/** Navigation action shown in the quick‑action grid. */
export interface QuickAction {
  label: string;
  route: string;
  icon: string;
  colorClass: string;
}

// ═══════════════════════════════════════════════════════════
//  MOCK DATA  (visual placeholder — replace with real services)
// ═══════════════════════════════════════════════════════════

const MOCK_USER = {
  username: 'Ash',
  avatarUrl: '',
  level: 12,
  experience: 2740,
  experienceToNext: 4000,
  credits: 1250,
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

const MOCK_PENDING_PACKS: PendingPack[] = [
  { packId: 'pp-1', packType: 'WELCOME', grantedAt: new Date().toISOString() },
  { packId: 'pp-2', packType: 'FREE', grantedAt: new Date().toISOString() },
  { packId: 'pp-3', packType: 'LEVEL_UP', grantedAt: new Date().toISOString() },
];

const MOCK_MISSIONS: Mission[] = [
  {
    id: 'm-1', title: 'Battle Starter',
    description: 'Win 3 matches with a basic Pokémon deck',
    progress: 2, maxProgress: 3, status: 'active',
    rewardLabel: '+200 XP',
  },
  {
    id: 'm-2', title: 'Water Collector',
    description: 'Collect 10 different Water-type cards',
    progress: 7, maxProgress: 10, status: 'active',
    rewardLabel: 'Water Booster Pack',
  },
  {
    id: 'm-3', title: 'Type Master',
    description: 'Win with each energy type',
    progress: 9, maxProgress: 9, status: 'completed',
    rewardLabel: '+500 XP',
  },
];

// ═══════════════════════════════════════════════════════════
//  COMPONENT
// ═══════════════════════════════════════════════════════════

@Component({
  selector: 'app-lobby-page',
  standalone: true,
  imports: [
    ButtonComponent,
    AvatarComponent,
    BadgeComponent,
    CardDisplayComponent,
    ScrollAreaComponent,
    LoadingSpinnerComponent,
  ],
  templateUrl: './lobby.page.html',
  styleUrl: './lobby.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LobbyPage {
  private readonly router = inject(Router);

  // ─── State ───────────────────────────────────────────────

  /** Quick-action navigation tiles. */
  readonly quickActions = signal<QuickAction[]>([
    { label: 'Jugar',       route: '/battle-mode', icon: '⚔️',  colorClass: 'qa-battle' },
    { label: 'Mis Mazos',   route: '/decks',       icon: '🃏',  colorClass: 'qa-decks' },
    { label: 'Pokédex',     route: '/pokedex',      icon: '📖',  colorClass: 'qa-pokedex' },
    { label: 'Sobres',      route: '/packs',        icon: '🎁',  colorClass: 'qa-packs' },
  ]);

  readonly username = signal(MOCK_USER.username);
  readonly avatarUrl = signal(MOCK_USER.avatarUrl);
  readonly level = signal(MOCK_USER.level);
  readonly experience = signal(MOCK_USER.experience);
  readonly experienceToNext = signal(MOCK_USER.experienceToNext);
  readonly credits = signal(MOCK_USER.credits);

  readonly recentCards = signal<Card[]>(MOCK_RECENT_CARDS);
  readonly pendingPacks = signal<PendingPack[]>(MOCK_PENDING_PACKS);
  readonly missions = signal<Mission[]>(MOCK_MISSIONS);

  readonly loading = signal(false);

  // ─── Derived ─────────────────────────────────────────────

  /** XP percentage toward next level. */
  readonly xpPercent = computed(() => {
    const total = this.experienceToNext();
    if (total <= 0) return 100;
    return Math.min(100, Math.round((this.experience() / total) * 100));
  });

  /** Only non‑locked missions. */
  readonly visibleMissions = computed(() =>
    this.missions().filter((m) => m.status !== 'locked'),
  );

  // ─── Helpers ─────────────────────────────────────────────

  missionProgress(m: Mission): number {
    if (m.maxProgress <= 0) return 0;
    return Math.min(100, Math.round((m.progress / m.maxProgress) * 100));
  }

  missionStatusLabel(m: Mission): string {
    const map: Record<Mission['status'], string> = {
      active: 'En curso',
      completed: 'Completada',
      locked: 'Bloqueada',
    };
    return map[m.status];
  }

  packTypeLabel(type: PackType): string {
    const map: Record<PackType, string> = {
      WELCOME: 'Welcome Pack',
      LEVEL_UP: 'Pack de Subida',
      FREE: 'Pack Gratuito',
      BASIC: 'Pack Básico',
      ADVANCED: 'Pack Avanzado',
    };
    return map[type];
  }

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

  onOpenPack(packId: string): void {
    // TODO: call pack-opening service / navigate to pack opening screen
  }
}
