import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';

/**
 * End-of-game screen. Shows victory or defeat and emits the exit action.
 */
@Component({
  selector: 'app-victory-screen',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="overlay" [class.overlay--win]="won" [class.overlay--lose]="!won">
      <div class="panel">
        <h1 class="title">{{ won ? 'VICTORY!' : 'DEFEAT' }}</h1>
        <p class="subtitle">{{ won ? 'Congratulations!' : 'Better luck next time' }}</p>
        <button class="exit" (click)="exit.emit()">BACK</button>
      </div>
    </div>
  `,
  styles: [`
    .overlay {
      position: fixed; inset: 0;
      display: flex; align-items: center; justify-content: center;
      z-index: 1800;
    }
    .overlay--win  { background: rgba(30, 132, 73, 0.85); }
    .overlay--lose { background: rgba(123, 36, 28, 0.85); }
    .panel {
      text-align: center;
      background: rgba(0, 0, 0, 0.35);
      padding: 40px 56px;
      border-radius: 12px;
      border: 3px solid rgba(255, 255, 255, 0.4);
    }
    .title { font-family: 'Press Start 2P', monospace; font-size: 28px; color: #fff; margin: 0 0 12px; }
    .subtitle { font-family: 'Inter', sans-serif; font-size: 15px; color: rgba(255, 255, 255, 0.9); margin: 0 0 28px; }
    .exit {
      height: 44px; padding: 0 28px;
      background: #52aff1; color: #fff;
      border: 2px solid black; border-radius: 6px;
      font-family: 'Press Start 2P', monospace; font-size: 11px; cursor: pointer;
      box-shadow: 4px 3px 1px 1px rgba(0, 0, 0, 0.3);
    }
    .exit:hover { filter: brightness(1.1); }
  `]
})
export class VictoryScreenComponent {
  @Input() won = false;
  @Output() exit = new EventEmitter<void>();
}
