import { ChangeDetectionStrategy, Component, EventEmitter, inject, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { GameStateService } from '../../../core/services/game-state.service';
import { BattleActionService } from '../../../core/services/battle-action.service';

/**
 * ({@link GameStateService}). 
 * {@link BattleActionService}.
 */
@Component({
  selector: 'app-action-panel',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="action-panel">
      <button
        class="action-btn action-btn--attack"
        [disabled]="!(canAttack$ | async)"
        (click)="attack.emit()">
        ATTACK
      </button>

      <button
        class="action-btn"
        [disabled]="!(canAttachEnergy$ | async)"
        (click)="attachEnergy.emit()">
        ENERGY
      </button>

      <button
        class="action-btn"
        [disabled]="!(canRetreat$ | async)"
        (click)="retreat.emit()">
        RETREAT
      </button>

      <button
        class="action-btn"
        [disabled]="!(canPlaySupporter$ | async)"
        (click)="playSupporter.emit()">
        SUPPORTER
      </button>

      <button
        class="action-btn action-btn--end"
        [disabled]="!(canEndTurn$ | async)"
        (click)="onEndTurn()">
        FIN TURNO
      </button>
    </div>
  `,
  styles: [`
    .action-panel {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      padding: 12px;
      background: rgba(0, 0, 0, 0.55);
      border: 2px solid rgba(255, 255, 255, 0.15);
      border-radius: 6px;
    }
    .action-btn {
      flex: 1 1 auto;
      min-width: 96px;
      height: 40px;
      background: #52aff1;
      color: #fff;
      border: 2px solid black;
      border-radius: 5px;
      font-family: 'Press Start 2P', monospace;
      font-size: 8px;
      cursor: pointer;
      box-shadow: 3px 2px 1px 1px rgba(0, 0, 0, 0.25);
    }
    .action-btn--attack { background: #c0392b; }
    .action-btn--end { background: #8033cc; }
    .action-btn:disabled { opacity: 0.45; cursor: not-allowed; box-shadow: none; }
    .action-btn:not(:disabled):hover { filter: brightness(1.1); }
  `]
})
export class ActionPanelComponent {
  private readonly gs = inject(GameStateService);
  private readonly actions = inject(BattleActionService);

  readonly canAttack$ = this.gs.canAttack();
  readonly canAttachEnergy$ = this.gs.canAttachEnergy();
  readonly canRetreat$ = this.gs.canRetreat();
  readonly canPlaySupporter$ = this.gs.canPlaySupporter();
  readonly canEndTurn$ = this.gs.canEndTurn();

  @Output() attack = new EventEmitter<void>();
  @Output() attachEnergy = new EventEmitter<void>();
  @Output() retreat = new EventEmitter<void>();
  @Output() playSupporter = new EventEmitter<void>();

  onEndTurn(): void {
    this.actions.endTurn();
  }
}
