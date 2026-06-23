import { ChangeDetectionStrategy, Component } from '@angular/core';
import { BattleIntroComponent } from '../../shared/components/battle-intro/battle-intro';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-game-page',
  standalone: true,
  templateUrl: './game.page.html',
  styleUrl: './game.page.css',
  imports: [BattleIntroComponent, CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class GamePage {
  showIntro = true;

  onIntroComplete() {
    setTimeout(() => {
      this.showIntro = false;
    }, 500);
  }
}
