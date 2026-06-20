import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-deck-editor-page',
  standalone: true,
  templateUrl: './deck-editor.page.html',
  styleUrl: './deck-editor.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckEditorPage {}
