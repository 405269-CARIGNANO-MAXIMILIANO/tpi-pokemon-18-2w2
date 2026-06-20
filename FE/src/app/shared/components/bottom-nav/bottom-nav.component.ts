import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { RouterLink } from '@angular/router';

type ActiveTab = 'lobby' | 'pokedex' | 'decks' | 'battle' | 'packs';

interface NavTab {
  id: ActiveTab;
  label: string;
  emoji: string;
  route: string;
}

@Component({
  selector: 'app-bottom-nav',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './bottom-nav.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BottomNavComponent {
  @Input() activeTab: ActiveTab = 'lobby';

  readonly tabs: NavTab[] = [
    { id: 'lobby',   label: 'Home',   emoji: '🏠', route: '/lobby'   },
    { id: 'pokedex', label: 'Cards',  emoji: '📖', route: '/pokedex' },
    { id: 'decks',   label: 'Decks',  emoji: '🃏', route: '/decks'   },
    { id: 'battle',  label: 'Battle', emoji: '⚔️', route: '/battle'  },
    { id: 'packs',   label: 'Packs',  emoji: '📦', route: '/packs'   },
  ];

  tabClasses(tabId: ActiveTab): string {
    const base = 'flex-1 flex flex-col items-center gap-1 px-3 py-2 font-press-start text-[7px] border-t-2 no-underline transition-colors';
    const active = tabId === this.activeTab
      ? 'text-[#00e3b4] border-[#00e3b4]'
      : 'text-[#232323] border-transparent hover:text-[#00e3b4]';
    return `${base} ${active}`;
  }
}
