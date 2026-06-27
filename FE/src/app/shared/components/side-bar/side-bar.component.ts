import { ChangeDetectionStrategy, Component, Input, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

interface NavItem {
  label: string;
  route: string;
  imagen: string;
}

@Component({
  selector: 'app-side-bar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './side-bar.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class SideBarComponent {
  @Input() playerId: string | null = null;
  logout = output<void>();

  readonly navItems: NavItem[] = [

    { label: 'Home', route: '/lobby', imagen: '/icons/Group.svg' },
    { label: 'Cards', route: '/pokedex', imagen: '/icons/arcticons_pokemon-tcgp.svg' },
    { label: 'Decks', route: '/decks', imagen: '/icons/Vector.svg' },
    { label: 'Trades', route: '/trades', imagen: '/icons/Trade.svg' },
    { label: 'Battle', route: '/game', imagen: '/icons/arcticons_pokemon-masters-ex-alt-2.svg' },
    { label: 'Profile', route: `/player`, imagen: '/icons/arcticons_pokemon-sleep.svg' },
    { label: 'Home',    route: '/lobby',    imagen: '/icons/Group.svg' },
    { label: 'Cards',   route: '/pokedex',  imagen: '/icons/arcticons_pokemon-tcgp.svg' },
    { label: 'Decks',   route: '/decks',    imagen: '/icons/Vector.svg' },
    { label: 'Packs',   route: '/packs',    imagen: '/icons/arcticons_pokemon-tcgp.svg' },
    // { label: 'Trade', route: '/trade', imagen: '/trade.png' },
    { label: 'Battle',  route: '/battle-mode', imagen: '/icons/arcticons_pokemon-masters-ex-alt-2.svg' },
    { label: 'Profile', route: '/player',   imagen: '/icons/arcticons_pokemon-sleep.svg' }
  ];

  onLogout(): void {
    this.logout.emit();
  }
}
