import {
  Component,
  OnInit,
  OnDestroy,
  Output,
  EventEmitter,
} from '@angular/core';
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
        style({ opacity: 0, transform: 'scale(0.7) translateY(40px)' }),
        animate(
          '500ms cubic-bezier(.34,1.56,.64,1)',
          style({ opacity: 1, transform: 'scale(1) translateY(0)' })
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
 
  lidOpen        = false;
  vsVisible      = false;
  overlayState: 'visible' | 'hidden' = 'visible';
 
  readonly cards = [
    { cls: 'c1' },
    { cls: 'c2' },
    { cls: 'c3' },
    { cls: 'c4' },
    { cls: 'c5' },
  ];
 
  private timers: ReturnType<typeof setTimeout>[] = [];
 
  ngOnInit(): void {
    this.timers.push(setTimeout(() => (this.lidOpen = true), 700));
    this.timers.push(setTimeout(() => (this.vsVisible = true), 2000));
    this.timers.push(
      setTimeout(() => {
        this.overlayState = 'hidden';
        this.timers.push(
          // matches the 600ms overlay fade so the board appears right as it fades out
          setTimeout(() => this.introComplete.emit(), 600)
        );
      }, 3200)
    );
  }
 
  ngOnDestroy(): void {
    this.timers.forEach(clearTimeout);
  }
 
  skip(): void {
    this.timers.forEach(clearTimeout);
    this.overlayState = 'hidden';
    this.timers.push(setTimeout(() => this.introComplete.emit(), 300));
  }
}