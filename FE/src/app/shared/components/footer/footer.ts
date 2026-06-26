import { Component } from '@angular/core';

@Component({
  selector: 'app-footer',
  imports: [],
  template: `
    <div class="flex flex-col items-center justify-center p-4text-center text-sm text-gray-800">
      <span class="w-full b-gray-900 border-gray-500 border-1"></span>
      <div class="flex flex-col items-center justify-center p-2">
        <p>PokeDeck Manager</p>
        <p>©2026 PokeDeck Manager</p>
        Developed by UTN - TPI 2026
      </div>
    </div>
  `,
})
export class Footer {

}
