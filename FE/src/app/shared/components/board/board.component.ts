import {
  AfterViewChecked,
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  inject,
  ViewChild,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { PokemonCardInPlayComponent } from '../pokemon-card-in-play/pokemon-card-in-play.component';
import { BenchComponent } from '../bench/bench.component';
import { HandComponent } from '../hand/hand.component';
import { LogPanelComponent } from '../log-panel/log-panel.component';
import { NotificationOverlayComponent } from '../notification-overlay/notification-overlay.component';
import { AttackSelectorComponent } from '../attack-selector/attack-selector.component';
import { ReplacementSelectorComponent } from '../replacement-selector/replacement-selector.component';
import { CardTargetSelectorComponent } from '../card-target-selector/card-target-selector.component';
import { EvolutionTargetSelectorComponent, type EvolutionTarget } from '../evolution-target-selector/evolution-target-selector.component';
import { VictoryScreenComponent } from '../victory-screen/victory-screen.component';
import { GameStateService } from '../../../core/services/game-state.service';
import { BattleActionService } from '../../../core/services/battle-action.service';
import type { AttackInfo, CardInfo, PokemonInPlay } from '../../models/game-state.model';

/**
 * Battle board: full game screen. Reads state from {@link GameStateService}, renders both
 * players' fields + hand inside the console layout, and routes interactions through
 * {@link BattleActionService}.
 */
@Component({
  selector: 'app-board',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    PokemonCardInPlayComponent,
    BenchComponent,
    HandComponent,
    LogPanelComponent,
    NotificationOverlayComponent,
    AttackSelectorComponent,
    ReplacementSelectorComponent,
    CardTargetSelectorComponent,
    EvolutionTargetSelectorComponent,
    VictoryScreenComponent
  ],
  templateUrl: './board.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BoardComponent implements AfterViewChecked {

  @ViewChild('logContainer') private logContainer?: ElementRef<HTMLElement>;
  private readonly gs = inject(GameStateService);
  private readonly actions = inject(BattleActionService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly myPlayer$ = this.gs.getMyPlayer();
  readonly opponent$ = this.gs.getOpponent();
  readonly isMyTurn$ = this.gs.isMyTurn();
  readonly needsReplacement$ = this.gs.needsReplacement();
  readonly needsActiveSetup$ = this.gs.needsActiveSetup();
  readonly events$ = this.gs.getEvents();
  readonly isGameOver$ = this.gs.isGameOver();
  readonly winner$ = this.gs.getWinner();
  readonly actionPending$ = this.gs.isActionPending();

  myPlayerId = '';
  chatMessage = '';
  /** True while a setup-active request is in flight — prevents double-submissions. */
  settingUpActive = false;

  showAttackSelector = false;
  showReplacementSelector = false;
  /** Open while the player chooses where to play a Pokémon card (Active / Bench). */
  showCardTargetSelector = false;
  /** The Pokémon card waiting for an Active/Bench placement decision. */
  cardToPlace: CardInfo | null = null;
  /** Open while the player chooses which in-play Pokémon to evolve. */
  showEvolutionTargetSelector = false;
  /** The evolution card pending a target selection. */
  evolutionCard: CardInfo | null = null;
  /** Eligible targets for the pending evolution card. */
  evolutionTargets: EvolutionTarget[] = [];
  /** True while the player is choosing which Pokémon receives an energy card. */
  attachMode = false;
  /** The energy card waiting for a target Pokémon. */
  energyToAttach: CardInfo | null = null;
  /** True while the player is choosing the Bench Pokémon to switch in via retreat. */
  retreatMode = false;
  /** Hand card shown enlarged in the detail modal (null = closed). */
  detailCard: CardInfo | null = null;
  /** The hand card currently being dragged (drag & drop to play); null when not dragging. */
  draggedCard: CardInfo | null = null;
  /** Attacks of my active Pokémon, populated when the attack selector opens. */
  availableAttacks: AttackInfo[] = [];

  private myTurn = false;
  /** True during SETUP while this player still has to choose their initial Active Pokémon. */
  private needsSetup = false;
  private opponentActiveId: string | null = null;
  private myActiveId: string | null = null;
  private myActiveAttacks: AttackInfo[] = [];
  private myHand: CardInfo[] = [];
  myActivePokemon: PokemonInPlay | null = null;
  private myBench: PokemonInPlay[] = [];

  constructor() {
    this.gs.getMyPlayerId().pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(id => (this.myPlayerId = id ?? ''));
    this.isMyTurn$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(turn => (this.myTurn = turn));
    this.opponent$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(opp => (this.opponentActiveId = opp?.activePokemon?.id ?? null));
    this.myPlayer$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(me => {
        this.myActiveAttacks = me?.activePokemon?.attacks ?? [];
        this.myActiveId = me?.activePokemon?.id ?? null;
        this.myHand = me?.hand ?? [];
        this.myActivePokemon = me?.activePokemon ?? null;
        this.myBench = me?.bench ?? [];
      });
    // A KO that leaves no active Pokémon forces the replacement modal.
    this.needsReplacement$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(needs => (this.showReplacementSelector = needs));
    // Track SETUP so a Basic dropped on the empty Active slot starts the match correctly.
    this.needsActiveSetup$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(needs => (this.needsSetup = needs));
  }

  /** Builds a fixed-length array so the template can render N card backs. */
  range(n: number): number[] {
    return Array.from({ length: Math.max(0, n) }, (_, i) => i);
  }

  /** Basic Pokémon in hand — the valid choices for the initial Active during SETUP. */
  get setupBasics(): CardInfo[] {
    return this.myHand.filter(c =>
      c.type?.toUpperCase() === 'POKEMON' && (c.subtype ?? '').toUpperCase() === 'BASIC');
  }

  /** Confirms the chosen Basic as the initial Active (starts the match). */
  onChooseSetupActive(cardId: string): void {
    if (this.settingUpActive) return;
    this.settingUpActive = true;
    this.actions.chooseReplacement(cardId);
  }

  /** Opens the attack selector for the active Pokémon (turn action "Attack"). */
  onAttackClick(): void {
    if (this.myTurn && this.myActiveId) {
      this.availableAttacks = this.myActiveAttacks;
      this.showAttackSelector = true;
    }
  }

  // Clicking the active Pokémon attaches the pending energy (if any), otherwise attacks.
  onActivePokemonClick(): void {
    if (this.attachMode) {
      if (this.myActiveId) this.attachEnergyTo(this.myActiveId);
      return;
    }
    if (this.retreatMode) {
      // You retreat *into* a Bench Pokémon — clicking the Active does nothing here.
      return;
    }
    this.onAttackClick();
  }

  onAttackSelected(attackName: string): void {
    this.showAttackSelector = false;
    this.actions.attack(attackName, this.opponentActiveId ?? '');
  }

  onBenchPokemonSelected(pokemonId: string): void {
    // The bench becomes selectable for energy attachment, retreat, and KO replacement.
    if (this.attachMode) {
      this.attachEnergyTo(pokemonId);
      return;
    }
    if (this.retreatMode) {
      this.retreatTo(pokemonId);
      return;
    }
    this.actions.chooseReplacement(pokemonId);
  }

  /** Attaches the pending energy card to the chosen Pokémon and exits attach mode. */
  private attachEnergyTo(pokemonId: string): void {
    if (this.energyToAttach) {
      this.actions.attachEnergy(this.energyToAttach.id, pokemonId);
    }
    this.cancelAttach();
  }

  cancelAttach(): void {
    this.attachMode = false;
    this.energyToAttach = null;
  }

  /** Enters retreat mode: the player then picks the Bench Pokémon to switch in. */
  startRetreat(): void {
    if (!this.myTurn) return;
    this.cancelAttach();
    this.retreatMode = true;
  }

  /** Retreats the Active Pokémon, switching in the chosen Bench Pokémon (pays the retreat cost). */
  private retreatTo(pokemonId: string): void {
    this.actions.retreat(pokemonId);
    this.cancelRetreat();
  }

  cancelRetreat(): void {
    this.retreatMode = false;
  }

  onReplacementSelected(pokemonId: string): void {
    this.showReplacementSelector = false;
    this.actions.chooseReplacement(pokemonId);
  }

  /** A card was clicked in hand: open the detail modal so the player can read it and choose to play it. */
  onCardPlayed(event: { cardId: string; targetId?: string }): void {
    const card = this.myHand.find(c => c.id === event.cardId);
    if (!card) return;
    this.detailCard = card;
  }

  closeDetail(): void {
    this.detailCard = null;
  }

  /** Label for the detail modal's primary action, based on the card type. */
  get detailActionLabel(): string {
    switch (this.detailCard?.type?.toUpperCase()) {
      case 'ENERGY':  return '⚡ Attach';
      case 'POKEMON': return '▶ Play';
      default:        return '▶ Play';
    }
  }

  /**
   * Plays the card shown in the detail modal. Pokémon open the Active/Bench selector, energy
   * enters "attach mode" (choose the target Pokémon), anything else is played straight away.
   */
  playDetailCard(): void {
    const card = this.detailCard;
    if (!card || !this.myTurn) return;
    this.closeDetail();

    switch (card.type?.toUpperCase()) {
      case 'POKEMON':
        if ((card.subtype ?? 'BASIC').toUpperCase() !== 'BASIC') {
          this.openEvolutionTargetSelector(card);
        } else {
          this.cardToPlace = card;
          this.showCardTargetSelector = true;
        }
        break;
      case 'ENERGY':
        this.cancelRetreat();
        this.energyToAttach = card;
        this.attachMode = true;
        break;
      default:
        this.actions.playCard(card.id);
    }
  }

  /** Resolves the Active/Bench choice for the pending Pokémon card. */
  onCardTargetSelected(target: 'ACTIVE' | 'BENCH'): void {
    if (this.cardToPlace) {
      this.actions.playCard(this.cardToPlace.id, undefined, target);
    }
    this.closeCardTargetSelector();
  }

  closeCardTargetSelector(): void {
    this.showCardTargetSelector = false;
    this.cardToPlace = null;
  }

  private openEvolutionTargetSelector(card: CardInfo): void {
    const needed = (card.evolvesFrom ?? '').toLowerCase();
    const targets: EvolutionTarget[] = [];
    if (this.myActivePokemon && this.myActivePokemon.name.toLowerCase() === needed) {
      targets.push({ pokemon: this.myActivePokemon, isActive: true });
    }
    for (const p of this.myBench) {
      if (p.name.toLowerCase() === needed) {
        targets.push({ pokemon: p, isActive: false });
      }
    }
    this.evolutionCard = card;
    this.evolutionTargets = targets;
    this.showEvolutionTargetSelector = true;
  }

  onEvolutionTargetSelected(pokemonId: string): void {
    if (this.evolutionCard) {
      this.actions.playCard(this.evolutionCard.id, pokemonId);
    }
    this.closeEvolutionTargetSelector();
  }

  closeEvolutionTargetSelector(): void {
    this.showEvolutionTargetSelector = false;
    this.evolutionCard = null;
    this.evolutionTargets = [];
  }

  // ── Drag & drop (RF-07): play hand cards by dragging them onto a target zone ──

  onHandDragStart(card: CardInfo): void {
    this.draggedCard = card;
  }

  onHandDragEnd(): void {
    this.draggedCard = null;
  }

  /** Allows a drop on a zone (the default DnD behaviour blocks drops unless prevented). */
  allowDrop(event: DragEvent): void {
    event.preventDefault();
  }

  /**
   * A hand card was dropped onto a Pokémon in play (Active or Bench):
   * Energy attaches, an evolution card evolves it, a Tool equips it.
   */
  onDropOnPokemon(pokemonId: string): void {
    const card = this.takeDragged();
    if (!card || !this.myTurn) return;
    const type = card.type?.toUpperCase();
    const isEvolution = type === 'POKEMON' && (card.subtype ?? '').toUpperCase() !== 'BASIC';
    if (type === 'ENERGY') {
      this.actions.attachEnergy(card.id, pokemonId);
    } else if (isEvolution || type === 'TRAINER') {
      this.actions.playCard(card.id, pokemonId);
    }
  }

  /** A Basic Pokémon was dropped onto the Bench. */
  onDropOnBench(): void {
    const card = this.takeDragged();
    if (!card || !this.myTurn) return;
    if (this.isBasicPokemon(card)) {
      this.actions.playCard(card.id, undefined, 'BENCH');
    }
  }

  /** Drop onto the Active zone: routes to the Active Pokémon if present, else to the empty slot. */
  onDropOnActiveZone(): void {
    if (this.myActiveId) {
      this.onDropOnPokemon(this.myActiveId);
    } else {
      this.onDropOnActiveSlot();
    }
  }

  /** A Basic was dropped onto the (empty) Active slot: choose it during SETUP, or play it to Active. */
  onDropOnActiveSlot(): void {
    const card = this.takeDragged();
    if (!card || !this.isBasicPokemon(card)) return;
    if (this.needsSetup) {
      this.actions.chooseReplacement(card.id);
    } else if (this.myTurn) {
      this.actions.playCard(card.id, undefined, 'ACTIVE');
    }
  }

  /** Consumes and returns the dragged card, clearing the drag state. */
  private takeDragged(): CardInfo | null {
    const card = this.draggedCard;
    this.draggedCard = null;
    return card;
  }

  private isBasicPokemon(card: CardInfo): boolean {
    return card.type?.toUpperCase() === 'POKEMON'
      && (card.subtype ?? '').toUpperCase() === 'BASIC';
  }

  /** Turn action "Pass turn": ends the human turn and hands play to the AI. */
  onEndTurn(): void {
    if (this.myTurn) {
      this.actions.endTurn();
    }
  }

  /** Surrender: confirms, then hands the win to the opponent and ends the match. */
  onAbandon(): void {
    if (confirm('Are you sure you want to surrender? This will end the match.')) {
      this.actions.abandon();
    }
  }

  sendChatMessage(): void {
    // No chat channel on the backend yet — clear the input.
    this.chatMessage = '';
  }

  onExit(): void {
    this.router.navigate(['/battle-mode']);
  }

  ngAfterViewChecked(): void {
    const el = this.logContainer?.nativeElement;
    if (el) el.scrollTop = el.scrollHeight;
  }
}
