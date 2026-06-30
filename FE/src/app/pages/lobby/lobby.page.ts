import { ChangeDetectionStrategy, Component, computed, inject, DestroyRef } from '@angular/core';
import { Router, NavigationEnd } from '@angular/router';
import { toSignal, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { BehaviorSubject, catchError, filter, of, switchMap } from 'rxjs';

// ─── Shared components ─────────────────────────────────────
import { CardDisplayComponent } from '../../shared/components/card-display/card-display.component';

// ─── Services ──────────────────────────────────────────────
import { DeckService } from '../../core/services/deck.service';
import { MissionService } from '../../core/services/mission.service';
import { PackService } from '../../core/services/pack.service';
import { PlayerService } from '../../core/services/player.service';

// ─── Domain models ─────────────────────────────────────────
import type { Card } from '../../shared/models/card.model';
import type { Deck } from '../../shared/models/deck.model';
import type { EnergyType } from '../../shared/models/energy-type.model';
import type { PackCard, PackHistoryEntry, PendingPack } from '../../shared/models/pack.model';
import type { PlayerCard } from '../../shared/models/player.model';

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
  private readonly destroyRef = inject(DestroyRef);
  private readonly playerService = inject(PlayerService);
  private readonly deckService = inject(DeckService);
  private readonly missionService = inject(MissionService);
  private readonly packService = inject(PackService);

  /** Trigger to re‑fetch data (e.g. after opening a pack). */
  private readonly refresh = new BehaviorSubject<void>(undefined);

  // ─── API observables (with error fallback) ────────────────

  private readonly player$ = this.playerService.getMe().pipe(
    catchError(() => of(null)),
  );

  /** Progress refreshes on every navigation to /lobby. */
  private readonly progress$ = this.refresh.pipe(
    switchMap(() => this.playerService.getProgress().pipe(
      catchError(() => of(null)),
    )),
  );

  /** My cards refresh on every navigation to /lobby. */
  private readonly playerCards$ = this.refresh.pipe(
    switchMap(() => this.playerService.getMyCards().pipe(
      catchError(() => of([] as PlayerCard[])),
    )),
  );

  private readonly decks$ = this.deckService.getDecks().pipe(
    catchError(() => of([] as Deck[])),
  );

  private readonly pendingPacks$ = this.packService.getPending().pipe(
    catchError(() => of([] as PendingPack[])),
  );

  private readonly missions$ = this.missionService.getOverview().pipe(
    catchError(() => of(null)),
  );

  private readonly packHistory$ = this.refresh.pipe(
    switchMap(() => this.packService.getHistory().pipe(
      catchError(() => of([] as PackHistoryEntry[])),
    )),
  );

  // ─── Signals ─────────────────────────────────────────────

  private readonly player = toSignal(this.player$, { initialValue: null });
  private readonly progress = toSignal(this.progress$, { initialValue: null });
  private readonly playerCards = toSignal(this.playerCards$, { initialValue: [] as PlayerCard[] });
  private readonly decks = toSignal(this.decks$, { initialValue: [] as Deck[] });
  private readonly pendingPacks = toSignal(this.pendingPacks$, { initialValue: [] as PendingPack[] });
  private readonly missions = toSignal(this.missions$, { initialValue: null });
  private readonly packHistory = toSignal(this.packHistory$, { initialValue: [] as PackHistoryEntry[] });

  readonly credits = computed(() => this.player()?.credits ?? 0);

  readonly username = computed(() => this.player()?.username ?? '---');
  readonly level = computed(() => this.progress()?.level ?? 0);
  readonly experience = computed(() => this.progress()?.experience ?? 0);
  readonly experienceToNext = computed(() => this.progress()?.experienceToNext ?? 0);

  /** Last 10 cards obtained from packs, newest pack first. Each is tagged with the pack-opening
   *  it came from, so the NEW badge only marks cards from the most recent pack — not every card
   *  that happens to share an id with one of them. */
  readonly recentCards = computed<{ key: string; card: Card; isNew: boolean }[]>(() => {
    const items: { key: string; card: Card; isNew: boolean }[] = [];
    const history = this.packHistory();
    for (let entryIndex = 0; entryIndex < history.length; entryIndex++) {
      const entry = history[entryIndex];
      for (let i = 0; i < entry.cardsObtained.length; i++) {
        if (items.length >= 10) break;
        items.push({
          key: `${entryIndex}-${i}`,
          card: this.packCardToCard(entry.cardsObtained[i]),
          isNew: entryIndex === 0,
        });
      }
      if (items.length >= 10) break;
    }
    return items;
  });

  /** Count of pending (non‑CLAIMED) missions across daily + weekly. */
  readonly pendingMissionsCount = computed(() => {
    const overview = this.missions();
    if (!overview) return 0;
    const all = [...overview.daily, ...overview.weekly];
    return all.filter(m => m.status !== 'CLAIMED').length;
  });

  /** Quick-action navigation tiles — POKEDEX subtitle is dynamically computed. */
  readonly quickActions = computed<QuickAction[]>(() => [
    { title: 'PLAY',      subtitle: 'Find match',                            route: '/battle-mode' },
    { title: 'MY DECKS',  subtitle: `${this.decks().length} active deck${this.decks().length === 1 ? '' : 's'}`,    route: '/decks' },
    { title: 'MY PROFILE',subtitle: 'View your profile',                     route: '/player' },
    { title: 'POKEDEX',   subtitle: `${this.playerCards().length} cards`,     route: '/pokedex' },
    { title: 'MISSIONS',  subtitle: `${this.pendingMissionsCount()} pending mission${this.pendingMissionsCount() === 1 ? '' : 's'}`, route: '/missions' },
    { title: 'PACKS',     subtitle: `${this.pendingPacks().length} pack${this.pendingPacks().length === 1 ? '' : 's'} available`,      route: '/packs' },
  ]);

  /** Whether core player data is still being fetched. */
  readonly loading = computed(() => this.player() === null || this.progress() === null);

  constructor() {
    // Re-fetch on every navigation to /lobby.
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      filter(e => e.urlAfterRedirects.endsWith('/lobby')),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(() => this.refresh.next());

    // Also refresh immediately when any pack is opened (even from another page).
    this.packService.packOpened$.pipe(
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(() => this.refresh.next());
  }

  // ─── Derived ─────────────────────────────────────────────

  /** XP percentage toward next level. */
  readonly xpPercent = computed(() => {
    const total = this.experienceToNext();
    if (total <= 0) return 100;
    return Math.min(100, Math.round((this.experience() / total) * 100));
  });

  // ─── Helpers ─────────────────────────────────────────────

  private packCardToCard(pc: PackCard): Card {
    return {
      id: pc.id,
      name: pc.name,
      supertype: pc.supertype,
      subtypes: pc.subtypes,
      hp: pc.hp,
      types: pc.types,
      rarity: pc.rarity,
      imageUrl: pc.images?.small ?? null,
      largeImageUrl: pc.images?.large ?? null,
      evolvesFrom: null,
      quantity: 1,
    };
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
}
