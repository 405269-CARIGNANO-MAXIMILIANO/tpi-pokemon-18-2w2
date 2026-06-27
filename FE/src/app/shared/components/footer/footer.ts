import { Component } from '@angular/core';

@Component({
  selector: 'app-footer',
  imports: [],
  template: `
    <div class="flex flex-col items-center justify-center py-1 text-xs text-gray-600">
      <span class="w-full border-t border-gray-400 mb-1"></span>
      <div class="flex flex-col items-center justify-center">
        <p>PokeDeck Manager — ©2026</p>
        <p>Developed by UTN · TPI 2026</p>
      </div>
    </div>
  `,
})
export class Footer {

}
