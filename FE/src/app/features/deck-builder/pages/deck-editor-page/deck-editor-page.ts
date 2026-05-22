import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-deck-editor-page',
  templateUrl: './deck-editor-page.html',
  styleUrl: './deck-editor-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckEditorPage {}
