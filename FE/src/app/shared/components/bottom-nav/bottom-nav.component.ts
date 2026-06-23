import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { RouterLink } from '@angular/router';

export type ActiveTab = 'lobby' | 'pokedex' | 'decks' | 'battle' | 'packs' | 'profile';

interface NavTab {
  id: ActiveTab;
  label: string;
  icon: string;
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
    { id: 'lobby',   label: 'Home',    icon: '/icons/Group.svg',                              route: '/lobby'   },
    { id: 'pokedex', label: 'Cards',   icon: '/icons/arcticons_pokemon-tcgp.svg',             route: '/pokedex' },
    { id: 'decks',   label: 'Decks',   icon: '/icons/Vector.svg',                             route: '/decks'   },
    { id: 'packs',   label: 'Trade',   icon: '/icons/game-icons_card-exchange.svg',           route: '/packs'   },
    { id: 'battle',  label: 'Battle',  icon: '/icons/arcticons_pokemon-masters-ex-alt-2.svg', route: '/battle'  },
    { id: 'profile', label: 'Profile', icon: '/icons/arcticons_pokemon-sleep.svg',            route: '/profile' },
  ];

  tabClasses(tabId: ActiveTab): string {
    const base = 'flex flex-col items-center gap-0.5 px-1 py-2 w-full font-press-start text-[6px] no-underline transition-colors rounded-xl';
    const active = tabId === this.activeTab
      ? 'text-[#232323] bg-white/60'
      : 'text-[#232323] hover:bg-white/40';
    return `${base} ${active}`;
  }
}
