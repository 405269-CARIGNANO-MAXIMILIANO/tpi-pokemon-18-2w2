import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-deck-list-page',
  standalone: true,
  templateUrl: './deck-list.page.html',
  styleUrl: './deck-list.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckListPage {}
