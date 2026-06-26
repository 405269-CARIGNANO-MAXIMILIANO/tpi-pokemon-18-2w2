import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-victory-screen',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="fixed inset-0 bg-black/70 flex items-center justify-center z-50">
      <div class="bg-[#fef0be] border-4 rounded-[10px] p-10 text-center shadow-2xl max-w-sm w-full mx-4"
           [ngClass]="isWinner ? 'border-[#f8c52c]' : 'border-[#e63946]'">

        <!-- Icon -->
        <div class="text-6xl mb-4">
          {{ isWinner ? '🏆' : '💀' }}
        </div>

        <!-- Title -->
        <h2 class="font-['Press_Start_2P'] text-[14px] mb-2"
            [ngClass]="isWinner ? 'text-[#f8c52c]' : 'text-[#e63946]'">
          {{ isWinner ? 'YOU WIN!' : 'YOU LOSE' }}
        </h2>

        <p class="font-['Press_Start_2P'] text-[8px] text-[#2e2e33]/60 mb-8">
          {{ isWinner ? 'Congratulations, Trainer!' : 'Better luck next time' }}
        </p>

        <!-- Buttons -->
        <div class="flex flex-col gap-3">
          <button class="w-full font-['Press_Start_2P'] text-[8px] text-white
                         bg-[#52aff1] border-2 border-black rounded-[5px] py-3
                         hover:brightness-110 transition-all shadow-[4px_4px_0_rgba(0,0,0,0.3)]"
                  (click)="exit.emit()">
            BACK TO MENU
          </button>
        </div>
      </div>
    </div>
  `
})
export class VictoryScreenComponent {
  @Input() winner: string | null = null;
  @Input() myPlayerId = '';
  @Output() exit = new EventEmitter<void>();

  get isWinner(): boolean {
    return this.winner === this.myPlayerId;
  }
}
