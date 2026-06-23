import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { BadgeComponent } from '../badge/badge.component';
import { Card } from '../../models/card.model';
import { EnergyType } from '../../models/energy-type.model';

@Component({
  selector: 'app-card-display',
  standalone: true,
  imports: [BadgeComponent],
  templateUrl: './card-display.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CardDisplayComponent {
  @Input() card!: Card;
  @Input() variant: 'pokemon' | 'energy' | 'trainer' = 'pokemon';
  @Input() selectable = false;
  @Input() selected = false;
  @Output() cardClicked = new EventEmitter<Card>();

  get energyType(): EnergyType | null {
    if (!this.card?.types?.length) return null;
    return this.card.types[0].toUpperCase() as EnergyType;
  }

  get containerClasses(): string {
    const base = 'relative border-2 border-[#232323] shadow-[5px_3px_0px_#000000a3] bg-white overflow-hidden transition-transform';
    const interactive = this.selectable ? 'cursor-pointer hover:-translate-y-1' : '';
    const highlight = this.selected ? 'ring-2 ring-[#00e3b4] ring-offset-1' : '';
    return `${base} ${interactive} ${highlight}`.trim();
  }

  onClick(): void {
    if (this.selectable) {
      this.cardClicked.emit(this.card);
    }
  }
}
