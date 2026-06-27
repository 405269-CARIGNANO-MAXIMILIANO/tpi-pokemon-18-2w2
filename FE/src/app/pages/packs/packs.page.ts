import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnDestroy,
  OnInit,
  inject
} from '@angular/core';
import { forkJoin, Subscription } from 'rxjs';
import { catchError, of } from 'rxjs';
import { PackService } from '../../core/services/pack.service';
import { PlayerService } from '../../core/services/player.service';
import { ModalComponent } from '../../shared/components/modal/modal.component';
import { LoadingSpinnerComponent } from '../../shared/components/loading-spinner/loading-spinner.component';
import type {
  FreePackStatus,
  PackCard,
  PackOpenResponse,
  PackType,
  PendingPack
} from '../../shared/models/pack.model';

interface PackGroup {
  packType: PackType;
  count: number;
  packs: PendingPack[];
}

@Component({
  selector: 'app-packs-page',
  standalone: true,
  imports: [ModalComponent, LoadingSpinnerComponent],
  templateUrl: './packs.page.html',
  styleUrl: './packs.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class PacksPage implements OnInit, OnDestroy {
  private readonly packService = inject(PackService);
  private readonly playerService = inject(PlayerService);
  private readonly cdr = inject(ChangeDetectorRef);

  loading = true;
  credits = 0;

  private creditsSub?: Subscription;

  pendingGroups: PackGroup[] = [];
  freeStatus: FreePackStatus | null = null;

  openingPackId: string | null = null;
  purchasing: 'BASIC' | 'ADVANCED' | null = null;
  claimingFree = false;

  showOpenModal = false;
  openResult: PackOpenResponse | null = null;
  errorMessage: string | null = null;

  animatingPackImage: string | null = null;
  private pendingOpenResult: PackOpenResponse | null = null;

  readonly BASIC_PRICE  = 100;
  readonly ADVANCED_PRICE = 175;

  readonly packLabels: Record<PackType, string> = {
    WELCOME:  'WELCOME PACK',
    LEVEL_UP: 'LEVEL UP PACK',
    FREE:     'FREE PACK',
    BASIC:    'BASIC PACK',
    ADVANCED: 'ADVANCED PACK',
  };

  readonly packColors: Record<PackType, string> = {
    WELCOME:  '#00e3b4',
    LEVEL_UP: '#f8c52c',
    FREE:     '#b2ffe3',
    BASIC:    '#52AFF2',
    ADVANCED: '#a855f7',
  };

  readonly packImages: Record<PackType, string> = {
    FREE:     'https://raw.githubusercontent.com/1niceroli/ptcg-assets/main/base2/packshots/Jungle_Booster_Flareon.webp',
    BASIC:    'https://raw.githubusercontent.com/1niceroli/ptcg-assets/main/base3/packshots/Fossil_Booster_Zapdos.webp',
    ADVANCED: 'https://raw.githubusercontent.com/1niceroli/ptcg-assets/main/base1/packshots/Base_Set_Booster_Charizard_Shadowless.webp',
    WELCOME:  'https://raw.githubusercontent.com/1niceroli/ptcg-assets/main/base1/packshots/Base_Set_Booster_Venusaur_Shadowless.webp',
    LEVEL_UP: 'https://raw.githubusercontent.com/1niceroli/ptcg-assets/main/base2/packshots/Jungle_Booster_Wigglytuff.webp',
  };

  readonly packCardCounts: Record<PackType, number> = {
    WELCOME:  10,
    LEVEL_UP: 5,
    FREE:     5,
    BASIC:    5,
    ADVANCED: 10,
  };

  ngOnInit(): void {
    this.creditsSub = this.playerService.creditsUpdate$.subscribe(credits => {
      this.credits = credits;
      this.cdr.markForCheck();
    });
    this.loadData();
    this.preloadSounds();
  }

  ngOnDestroy(): void {
    this.creditsSub?.unsubscribe();
  }

  private loadData(): void {
    this.loading = true;
    forkJoin({
      pending:    this.packService.getPending(),
      freeStatus: this.packService.getFreeStatus(),
      player:     this.playerService.getMe(),
    }).pipe(catchError(() => of(null))).subscribe(result => {
      if (result) {
        this.credits      = result.player.credits;
        this.freeStatus   = result.freeStatus;
        this.pendingGroups = this.groupByType(result.pending);
      }
      this.loading = false;
      this.cdr.markForCheck();
    });
  }

  private groupByType(packs: PendingPack[]): PackGroup[] {
    const map = new Map<PackType, PendingPack[]>();
    for (const pack of packs) {
      if (!map.has(pack.packType)) map.set(pack.packType, []);
      map.get(pack.packType)!.push(pack);
    }
    return Array.from(map.entries()).map(([packType, list]) => ({
      packType,
      count: list.length,
      packs: list,
    }));
  }

  openPack(group: PackGroup): void {
    const pack = group.packs[0];
    this.openingPackId = pack.packId;
    this.animatingPackImage = this.packImages[group.packType];
    this.pendingOpenResult = null;
    this.errorMessage = null;
    this.cdr.markForCheck();

    let apiDone = false;
    let animDone = false;

    const tryReveal = () => {
      if (!apiDone || !animDone) return;
      this.animatingPackImage = null;
      this.openResult = this.pendingOpenResult;
      this.showOpenModal = true;
      this.openingPackId = null;
      this.pendingOpenResult = null;
      this.loadData();
      this.cdr.markForCheck();
    };

    this.playPackSounds();
    setTimeout(() => { animDone = true; tryReveal(); }, 1700);

    this.packService.open(pack.packId).subscribe({
      next: result => {
        this.pendingOpenResult = result;
        apiDone = true;
        tryReveal();
      },
      error: () => {
        this.animatingPackImage = null;
        this.errorMessage = 'Could not open the pack. Please try again.';
        this.openingPackId = null;
        this.cdr.markForCheck();
      }
    });
  }

  claimFree(): void {
    this.claimingFree = true;
    this.errorMessage = null;
    this.cdr.markForCheck();

    this.packService.claimFree().subscribe({
      next: () => {
        this.claimingFree = false;
        this.loadData();
      },
      error: (err) => {
        this.claimingFree = false;
        this.errorMessage = err?.error?.message ?? 'Free pack not available yet.';
        this.cdr.markForCheck();
      }
    });
  }

  purchase(type: 'BASIC' | 'ADVANCED'): void {
    this.purchasing   = type;
    this.errorMessage = null;
    this.cdr.markForCheck();

    const call$ = type === 'BASIC'
      ? this.packService.purchaseBasic()
      : this.packService.purchaseAdvanced();

    call$.subscribe({
      next: () => {
        this.purchasing = null;
        this.loadData();
      },
      error: (err) => {
        this.purchasing   = null;
        this.errorMessage = err?.error?.message ?? 'Purchase failed. Check your credits.';
        this.cdr.markForCheck();
      }
    });
  }

  closeModal(): void {
    this.showOpenModal = false;
    this.openResult    = null;
  }

  colorFor(type: PackType): string {
    return this.packColors[type];
  }

  cardImageUrl(card: PackCard): string {
    return card.images?.small ?? '';
  }

  private readonly audioCache = new Map<string, HTMLAudioElement>();

  private readonly SOUNDS = {
    whoosh:  'https://raw.githubusercontent.com/abdulmominsakib/halal-sound-effects/main/transition_loading/soft_whoosh.mp3',
    shake:   'https://raw.githubusercontent.com/abdulmominsakib/halal-sound-effects/main/transition_loading/upward_swoosh.mp3',
    crack:   'https://raw.githubusercontent.com/abdulmominsakib/halal-sound-effects/main/success_confirmation/crystal_glass_clink.mp3',
    sparkle: 'https://raw.githubusercontent.com/abdulmominsakib/halal-sound-effects/main/success_confirmation/glass_tap_sparkle_1.mp3',
  };

  private preloadSounds(): void {
    Object.values(this.SOUNDS).forEach(src => {
      const audio = new Audio(src);
      audio.preload = 'auto';
      this.audioCache.set(src, audio);
    });
  }

  private playPackSounds(): void {
    this.playSound(this.SOUNDS.whoosh,  0.05, 0.7);
    this.playSound(this.SOUNDS.shake,   0.3,  0.5);
    this.playSound(this.SOUNDS.crack,   1.0,  0.8);
    this.playSound(this.SOUNDS.sparkle, 1.15, 0.6);
  }

  private playSound(src: string, delaySeconds: number, volume = 1): void {
    setTimeout(() => {
      const audio = this.audioCache.get(src) ?? new Audio(src);
      audio.currentTime = 0;
      audio.volume = volume;
      audio.play().catch(() => {});
    }, delaySeconds * 1000);
  }

  get hasPendingPacks(): boolean {
    return this.pendingGroups.length > 0;
  }

  get canBuyBasic(): boolean {
    return this.credits >= this.BASIC_PRICE;
  }

  get canBuyAdvanced(): boolean {
    return this.credits >= this.ADVANCED_PRICE;
  }
}
