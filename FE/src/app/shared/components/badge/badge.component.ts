import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { EnergyType } from '../../models/energy-type.model';

interface BadgeConfig {
  emoji: string;
  label: string;
  bgClass: string;
  textClass: string;
}

@Component({
  selector: 'app-badge',
  standalone: true,
  templateUrl: './badge.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BadgeComponent {
  @Input() type!: EnergyType;

  private readonly config: Record<EnergyType, BadgeConfig> = {
    FIRE:      { emoji: '🔥', label: 'Fire',      bgClass: 'bg-red-400',    textClass: 'text-[#232323]' },
    WATER:     { emoji: '💧', label: 'Water',     bgClass: 'bg-blue-400',   textClass: 'text-[#232323]' },
    GRASS:     { emoji: '🌿', label: 'Grass',     bgClass: 'bg-green-400',  textClass: 'text-[#232323]' },
    ELECTRIC:  { emoji: '⚡', label: 'Electric',  bgClass: 'bg-yellow-300', textClass: 'text-[#232323]' },
    PSYCHIC:   { emoji: '🔮', label: 'Psychic',   bgClass: 'bg-purple-400', textClass: 'text-white'      },
    FIGHTING:  { emoji: '👊', label: 'Fighting',  bgClass: 'bg-orange-400', textClass: 'text-[#232323]' },
    DARKNESS:  { emoji: '🌑', label: 'Darkness',  bgClass: 'bg-gray-700',   textClass: 'text-white'      },
    METAL:     { emoji: '⚙️', label: 'Metal',     bgClass: 'bg-gray-400',   textClass: 'text-[#232323]' },
    COLORLESS: { emoji: '⭐', label: 'Colorless', bgClass: 'bg-gray-200',   textClass: 'text-[#232323]' }
  };

  get current(): BadgeConfig {
    return this.config[this.type];
  }
}
