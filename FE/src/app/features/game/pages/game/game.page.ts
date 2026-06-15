import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-game-page',
  standalone: true,
  templateUrl: './game.page.html',
  styleUrl: './game.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class GamePage {}
