import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-lobby-page',
  templateUrl: './lobby-page.html',
  styleUrl: './lobby-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LobbyPage {}
