import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnDestroy,
  OnInit,
  inject
} from '@angular/core';
import { forkJoin, of, Subject } from 'rxjs';
import { catchError, debounceTime, distinctUntilChanged, map, switchMap, tap, takeUntil } from 'rxjs/operators';
import { TradeService } from '../../core/services/trade.service';
import { PlayerService } from '../../core/services/player.service';
import { CardService } from '../../core/services/card.service';
import { ButtonComponent, ModalComponent, CardComboComponent } from '../../shared/components';
import type { CardOption } from '../../shared/components';
import type { Trade, TradeCard, CreateTradeRequest } from '../../shared/models/trade.model';
import type { PlayerCard } from '../../shared/models/player.model';

type Tab = 'market' | 'mine' | 'history';

@Component({
  selector: 'app-trades-page',
  standalone: true,
  imports: [ButtonComponent, ModalComponent, CardComboComponent],
  templateUrl: './trades.page.html',
  styleUrl: './trades.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class TradesPage implements OnInit, OnDestroy {
  private readonly tradeService = inject(TradeService);
  private readonly playerService = inject(PlayerService);
  private readonly cardService = inject(CardService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroy$ = new Subject<void>();

  static readonly REQUIRED_LEVEL = 15;

  openTrades: Trade[] = [];
  myOpenTrades: Trade[] = [];
  historyTrades: Trade[] = [];
  myId = '';
  myUsername = '';
  myLevel = 0;
  loading = true;

  activeTab: Tab = 'market';

  showCreateModal = false;
  createOfferedCardId = '';
  createRequestedCardId = '';
  createError = '';
  creating = false;

  private myCards: PlayerCard[] = [];
  private playerMap = new Map<string, string>();
  offeredOptions: CardOption[] = [];
  requestedOptions: CardOption[] = [];
  requestedLoading = false;
  private readonly requestedSearch$ = new Subject<string>();

  tradeToAccept: Trade | null = null;
  tradeToCancel: Trade | null = null;
  actionLoading = false;
  actionError = '';
  acceptResultIncomplete = false;

  showTradeSuccess = false;
  tradeSuccessGive: TradeCard | null = null;
  tradeSuccessGet: TradeCard | null = null;

  ngOnInit(): void {
    forkJoin({
      player:   this.playerService.getMe(),
      progress: this.playerService.getProgress().pipe(catchError(() => of({ level: 0, experience: 0, experienceToNext: 0 })))
    }).pipe(takeUntil(this.destroy$)).subscribe({
      next: ({ player, progress }) => {
        this.myId = player.id;
        this.myUsername = player.username;
        this.myLevel = progress.level;
        this.playerMap.set(player.id, player.username);
        this.loadData();
      },
      error: () => { this.loading = false; this.cdr.markForCheck(); }
    });

    this.requestedSearch$.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      switchMap(term => {
        if (term.length < 2) {
          this.requestedOptions = [];
          this.requestedLoading = false;
          this.cdr.markForCheck();
          return of(null);
        }
        this.requestedLoading = true;
        this.cdr.markForCheck();
        return this.cardService.getCards({ search: term, size: 20 }).pipe(
          catchError(() => of(null))
        );
      }),
      takeUntil(this.destroy$)
    ).subscribe(cards => {
      if (cards) {
        this.requestedOptions = cards.map(c => ({ id: c.id, label: c.name }));
      }
      this.requestedLoading = false;
      this.cdr.markForCheck();
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  private loadData(): void {
    this.loading = true;
    this.cdr.markForCheck();

    forkJoin({
      open:    this.tradeService.getOpenTrades().pipe(catchError(() => of([] as Trade[]))),
      myOpen:  this.tradeService.getMyOpenTrades().pipe(catchError(() => of([] as Trade[]))),
      history: this.tradeService.getTradeHistory().pipe(catchError(() => of([] as Trade[]))),
      myCards: this.playerService.getMyCards().pipe(catchError(() => of([] as PlayerCard[])))
    }).pipe(
      switchMap(({ open, myOpen, history, myCards }) => {
        this.openTrades = open.filter(t => t.offererId !== this.myId);
        this.myOpenTrades = myOpen;
        this.historyTrades = history;
        this.myCards = myCards;

        const allTrades = [...open, ...myOpen, ...history];
        const missingPlayerIds = [...new Set(
          allTrades.flatMap(t => [t.offererId, t.receiverId].filter(Boolean) as string[])
        )].filter(id => !this.playerMap.has(id));

        if (missingPlayerIds.length === 0) return of(null);
        return forkJoin(missingPlayerIds.map(id =>
          this.playerService.getPlayerById(id).pipe(catchError(() => of(null)))
        )).pipe(
          tap(players => players.forEach((p, i) => { if (p) this.playerMap.set(missingPlayerIds[i], p.username); })),
          map(() => null)
        );
      }),
      takeUntil(this.destroy$)
    ).subscribe({
      next: () => { this.loading = false; this.cdr.markForCheck(); },
      error: () => { this.loading = false; this.cdr.markForCheck(); }
    });
  }

  playerName(id: string | null): string {
    if (!id) return '';
    return this.playerMap.get(id) ?? 'Player';
  }

  get currentTrades(): Trade[] {
    switch (this.activeTab) {
      case 'mine':    return this.myOpenTrades;
      case 'history': return this.historyTrades;
      default:        return this.openTrades;
    }
  }

  get openTradeCount(): number {
    return this.myOpenTrades.length;
  }

  get canTrade(): boolean {
    return this.myLevel >= TradesPage.REQUIRED_LEVEL;
  }

  get canCreate(): boolean {
    return this.canTrade && this.openTradeCount < 3;
  }

  setTab(tab: Tab): void {
    this.activeTab = tab;
    this.cdr.markForCheck();
  }

  openCreate(): void {
    this.createOfferedCardId = '';
    this.createRequestedCardId = '';
    this.createError = '';
    this.offeredOptions = this.buildOfferedOptions('');
    this.requestedOptions = [];
    this.showCreateModal = true;
    this.cdr.markForCheck();
  }

  closeCreate(): void {
    this.showCreateModal = false;
    this.cdr.markForCheck();
  }

  onOfferedSearch(term: string): void {
    this.offeredOptions = this.buildOfferedOptions(term);
    this.cdr.markForCheck();
  }

  onOfferedSelect(id: string): void {
    this.createOfferedCardId = id;
  }

  onRequestedSearch(term: string): void {
    this.requestedSearch$.next(term);
  }

  onRequestedSelect(id: string): void {
    this.createRequestedCardId = id;
  }

  private buildOfferedOptions(term: string): CardOption[] {
    const lower = term.toLowerCase();
    return this.myCards
      .filter(pc => pc.card && (!lower || pc.card.name.toLowerCase().includes(lower)))
      .slice(0, 30)
      .map(pc => ({
        id: pc.card!.id,
        label: pc.quantity > 1 ? `${pc.card!.name} (x${pc.quantity})` : pc.card!.name
      }));
  }

  submitCreate(): void {
    if (!this.createOfferedCardId || !this.createRequestedCardId) {
      this.createError = 'Please select both cards.';
      this.cdr.markForCheck();
      return;
    }
    const dto: CreateTradeRequest = {
      offeredCardId: this.createOfferedCardId,
      requestedCardId: this.createRequestedCardId
    };
    this.creating = true;
    this.createError = '';
    this.cdr.markForCheck();

    this.tradeService.createTrade(dto).subscribe({
      next: () => {
        this.creating = false;
        this.showCreateModal = false;
        this.loadData();
      },
      error: (err) => {
        this.creating = false;
        this.createError = this.mapCreateError(err);
        this.cdr.markForCheck();
      }
    });
  }

  private mapCreateError(err: any): string {
    const msg = (err?.error?.message ?? '') as string;
    if (msg.includes('Maximum') || msg.includes('3 open trades')) return 'You already have 3 open trades. Cancel one to create another.';
    if (msg.includes('do not own')) return 'You do not own the offered card.';
    if (msg) return msg;
    return 'An error occurred. Please try again.';
  }

  confirmAccept(trade: Trade): void {
    this.tradeToAccept = trade;
    this.actionError = '';
    this.acceptResultIncomplete = false;
    this.cdr.markForCheck();
  }

  confirmCancel(trade: Trade): void {
    this.tradeToCancel = trade;
    this.actionError = '';
    this.cdr.markForCheck();
  }

  closeActionModals(): void {
    this.tradeToAccept = null;
    this.tradeToCancel = null;
    this.actionError = '';
    this.actionLoading = false;
    this.acceptResultIncomplete = false;
    this.cdr.markForCheck();
  }

  acceptTrade(): void {
    if (!this.tradeToAccept) return;
    const id = this.tradeToAccept.id;
    this.actionLoading = true;
    this.cdr.markForCheck();

    this.tradeService.acceptTrade(id).subscribe({
      next: (updated) => {
        this.actionLoading = false;
        if (updated.status === 'INCOMPLETE') {
          this.acceptResultIncomplete = true;
          this.loadData();
          this.cdr.markForCheck();
        } else {
          this.tradeSuccessGive = updated.requestedCard;
          this.tradeSuccessGet = updated.offeredCard;
          this.tradeToAccept = null;
          this.showTradeSuccess = true;
          this.cdr.markForCheck();
          setTimeout(() => {
            this.showTradeSuccess = false;
            this.cdr.markForCheck();
            this.loadData();
          }, 5200);
        }
      },
      error: (err) => this.handleActionError(err)
    });
  }

  cancelTrade(): void {
    if (!this.tradeToCancel) return;
    const id = this.tradeToCancel.id;
    this.actionLoading = true;
    this.cdr.markForCheck();

    this.tradeService.cancelTrade(id).subscribe({
      next: () => {
        this.tradeToCancel = null;
        this.loadData();
      },
      error: (err) => this.handleActionError(err)
    });
  }

  private handleActionError(err: any): void {
    this.actionLoading = false;
    const msg = (err?.error?.message ?? '') as string;
    if (msg.includes('not the creator'))          this.actionError = 'You are not the creator of this trade.';
    else if (msg.includes('own trade'))           this.actionError = 'You cannot accept your own trade.';
    else if (msg.includes('do not own'))          this.actionError = "You don't have the required card to accept this trade.";
    else if (msg.includes('not found'))           this.actionError = 'Trade not found.';
    else if (msg.includes('not OPEN'))            this.actionError = 'This trade is no longer available.';
    else if (msg)                                 this.actionError = msg;
    else                                          this.actionError = 'An error occurred. Please try again.';
    this.cdr.markForCheck();
  }

  statusLabel(trade: Trade): string {
    const labels: Record<string, string> = {
      OPEN:       'OPEN',
      COMPLETED:  'COMPLETED',
      INCOMPLETE: 'INCOMPLETE',
      CANCELLED:  'CANCELLED'
    };
    return labels[trade.status] ?? trade.status;
  }

  statusColor(trade: Trade): string {
    const colors: Record<string, string> = {
      OPEN:       'bg-[#52AFF2] text-white',
      COMPLETED:  'bg-[#00e3b4] text-[#232323]',
      INCOMPLETE: 'bg-[#f8c52c] text-[#232323]',
      CANCELLED:  'bg-gray-400 text-white'
    };
    return colors[trade.status] ?? 'bg-gray-300 text-[#232323]';
  }

  formatDate(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('en-US', {
      day: '2-digit', month: '2-digit', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    });
  }
}
