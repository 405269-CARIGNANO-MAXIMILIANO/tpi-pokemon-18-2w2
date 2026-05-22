import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-game-page',
  templateUrl: './game-page.html',
  styleUrl: './game-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class GamePage {}
