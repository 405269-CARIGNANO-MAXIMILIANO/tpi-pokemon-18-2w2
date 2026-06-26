import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';

/** Selectable attack of the active Pokémon. */
export interface AttackOption {
  name: string;
  cost?: string[];
  damage?: string;
}

/**
 * Attack selection modal. Emits the chosen attack name or the cancellation.
 */
@Component({
  selector: 'app-attack-selector',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="overlay" (click)="cancelled.emit()">
      <div class="modal" (click)="$event.stopPropagation()">
        <h2>CHOOSE AN ATTACK</h2>
        <div class="attacks">
          <button
            type="button"
            class="attack"
            *ngFor="let attack of attacks; trackBy: trackByName"
            (click)="chosen.emit(attack.name)">
            <span class="attack-name">{{ attack.name }}</span>
            <span class="attack-dmg" *ngIf="attack.damage">{{ attack.damage }}</span>
            <span class="attack-cost" *ngIf="attack.cost?.length">{{ attack.cost!.join(' ') }}</span>
          </button>
          <p class="empty" *ngIf="attacks.length === 0">This Pokémon has no available attacks</p>
        </div>
        <button class="cancel" (click)="cancelled.emit()">CANCEL</button>
      </div>
    </div>
  `,
  styles: [`
    .overlay {
      position: fixed; inset: 0;
      background: rgba(0, 0, 0, 0.6);
      display: flex; align-items: center; justify-content: center;
      z-index: 1500;
    }
    .modal {
      background: #1d2733;
      border: 3px solid #c0392b;
      border-radius: 8px;
      padding: 24px;
      width: min(380px, 90vw);
    }
    h2 { font-family: 'Press Start 2P', monospace; font-size: 11px; color: #fff; margin: 0 0 16px; text-align: center; }
    .attacks { display: flex; flex-direction: column; gap: 10px; margin-bottom: 16px; }
    .attack {
      display: flex; flex-direction: column; gap: 3px;
      padding: 12px;
      border: 2px solid #2e2e33;
      border-radius: 6px;
      background: #fff;
      cursor: pointer;
      text-align: left;
    }
    .attack:hover { filter: brightness(0.97); }
    .attack-name { font-family: 'Press Start 2P', monospace; font-size: 9px; color: #2e2e33; }
    .attack-dmg { font-family: 'Inter', sans-serif; font-size: 13px; font-weight: 700; color: #c0392b; }
    .attack-cost { font-family: 'Inter', sans-serif; font-size: 11px; color: rgba(35, 35, 35, 0.6); }
    .empty { font-family: 'Inter', sans-serif; font-size: 12px; color: rgba(255, 255, 255, 0.7); }
    .cancel {
      width: 100%; height: 38px;
      background: #a6a6ad; color: #fff;
      border: 2px solid black; border-radius: 5px;
      font-family: 'Press Start 2P', monospace; font-size: 9px; cursor: pointer;
    }
  `]
})
export class AttackSelectorComponent {
  @Input() attacks: AttackOption[] = [];
  /** Emits the chosen attack name. */
  @Output() chosen = new EventEmitter<string>();
  @Output() cancelled = new EventEmitter<void>();

  trackByName(_index: number, attack: AttackOption): string {
    return attack.name;
  }
}
