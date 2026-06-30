import {
  ChangeDetectorRef,
  Component,
  OnInit,
  OnDestroy,
  Output,
  EventEmitter,
  inject,
} from '@angular/core';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import {
  trigger,
  state,
  style,
  animate,
  transition,
} from '@angular/animations';
 
@Component({
  selector: 'app-battle-intro',
  standalone: true,
  imports: [],                     // sin NgIf/NgFor — usamos @if / @for nativos de Angular 17+
  templateUrl: './battle-intro.html',
  styleUrl: './battle-intro.scss',
  animations: [
    trigger('overlayFade', [
      state('visible', style({ opacity: 1 })),
      state('hidden',  style({ opacity: 0, pointerEvents: 'none' })),
      transition('visible => hidden', animate('600ms ease')),
    ]),
    trigger('sceneAppear', [
      transition(':enter', [
        style({ opacity: 0, transform: 'scale(0.84) translateY(40px)' }),
        animate(
          '500ms cubic-bezier(.34,1.56,.64,1)',
          style({ opacity: 1, transform: 'scale(1.2) translateY(0)' })
        ),
      ]),
    ]),
    trigger('vsAppear', [
      state('hidden',  style({ opacity: 0, transform: 'scale(2) rotate(-10deg)' })),
      state('visible', style({ opacity: 1, transform: 'scale(1) rotate(0deg)' })),
      transition(
        'hidden => visible',
        animate('500ms cubic-bezier(.34,1.56,.64,1)')
      ),
    ]),
  ],
})
export class BattleIntroComponent implements OnInit, OnDestroy {
  /** Emitido cuando la intro termina o se saltea */
  @Output() introComplete = new EventEmitter<void>();

  private readonly cdr = inject(ChangeDetectorRef);
  private readonly sanitizer = inject(DomSanitizer);

  lidOpen        = false;
  vsVisible      = false;
  overlayState: 'visible' | 'hidden' = 'visible';
  typedHtml: SafeHtml = '';

  private readonly typewriterText =
    'POKEMON TCG\n> BATTLE START!\n───────────\nDealing cards...';

  readonly cards = [
    { cls: 'c1' }, { cls: 'c2' }, { cls: 'c3' }, { cls: 'c4' }, { cls: 'c5' },
    { cls: 'c6' }, { cls: 'c7' }, { cls: 'c8' }, { cls: 'c9' }, { cls: 'c10' },
  ];

  private timers: ReturnType<typeof setTimeout>[] = [];
  private typeInterval: ReturnType<typeof setInterval> | null = null;

  ngOnInit(): void {
    this.timers.push(setTimeout(() => {
      this.lidOpen = true;
      this.cdr.markForCheck();
    }, 700));

    // Start typewriter once screen becomes visible (lid open + fade-in delay = ~1300ms)
    this.timers.push(setTimeout(() => this.startTypewriter(), 1400));
    this.timers.push(setTimeout(() => {
      this.vsVisible = true;
      this.cdr.markForCheck();
    }, 2000));
    this.timers.push(
      setTimeout(() => {
        this.overlayState = 'hidden';
        this.cdr.markForCheck();
        this.timers.push(
          setTimeout(() => this.introComplete.emit(), 600)
        );
      }, 3800)
    );
  }

  ngOnDestroy(): void {
    this.timers.forEach(clearTimeout);
    if (this.typeInterval) clearInterval(this.typeInterval);
  }

  skip(): void {
    this.timers.forEach(clearTimeout);
    if (this.typeInterval) clearInterval(this.typeInterval);
    this.typedHtml = this.sanitizer.bypassSecurityTrustHtml(
      this.typewriterText.replace(/\n/g, '<br>')
    );
    this.overlayState = 'hidden';
    this.cdr.markForCheck();
    this.timers.push(setTimeout(() => this.introComplete.emit(), 300));
  }

  private startTypewriter(): void {
    let i = 0;
    let raw = '';
    this.typeInterval = setInterval(() => {
      if (i < this.typewriterText.length) {
        raw += this.typewriterText[i++];
        this.typedHtml = this.sanitizer.bypassSecurityTrustHtml(
          raw.replace(/\n/g, '<br>') + '<span class="cursor">▮</span>'
        );
        this.cdr.markForCheck();
      } else {
        if (this.typeInterval) clearInterval(this.typeInterval);
        this.typedHtml = this.sanitizer.bypassSecurityTrustHtml(
          raw.replace(/\n/g, '<br>')
        );
        this.cdr.markForCheck();
      }
    }, 45);
  }
}