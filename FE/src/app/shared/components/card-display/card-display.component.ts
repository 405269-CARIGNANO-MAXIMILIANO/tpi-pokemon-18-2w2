import {
  ChangeDetectionStrategy, Component, computed,
  EventEmitter, HostListener, Input, Output, signal
} from '@angular/core';
import { Card } from '../../models/card.model';
import { EnergyType } from '../../models/energy-type.model';

@Component({
  selector: 'app-card-display',
  standalone: true,
  imports: [],
  templateUrl: './card-display.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CardDisplayComponent {
  @Input() card!: Card;
  @Input() variant: 'pokemon' | 'energy' | 'trainer' = 'pokemon';
  @Input() selectable = false;
  @Input() selected = false;
  @Output() cardClicked = new EventEmitter<Card>();

  readonly showViewer = signal(false);
  readonly rotateX = signal(0);
  readonly rotateY = signal(0);
  readonly isTracking = signal(false);

  readonly cardTransform = computed(() =>
    `perspective(800px) rotateX(${this.rotateX()}deg) rotateY(${this.rotateY()}deg) scale(1.04)`
  );

  get energyType(): EnergyType | null {
    if (!this.card?.types?.length) return null;
    return this.card.types[0].toUpperCase() as EnergyType;
  }

  get containerClasses(): string {
    const base = 'relative border-2 border-[#232323] shadow-[5px_3px_0px_#000000a3] bg-white overflow-hidden cursor-pointer transition-transform hover:-translate-y-0.5';
    const highlight = this.selected ? 'ring-2 ring-[#00e3b4] ring-offset-1' : '';
    return `${base} ${highlight}`.trim();
  }

  onClick(): void {
    this.showViewer.set(true);
    if (this.selectable) {
      this.cardClicked.emit(this.card);
    }
  }

  closeViewer(): void {
    this.showViewer.set(false);
    this.rotateX.set(0);
    this.rotateY.set(0);
    this.isTracking.set(false);
  }

  onMouseMove(event: MouseEvent): void {
    const el = event.currentTarget as HTMLElement;
    const rect = el.getBoundingClientRect();
    const mx = (event.clientX - rect.left - rect.width / 2) / (rect.width / 2);
    const my = (event.clientY - rect.top - rect.height / 2) / (rect.height / 2);
    this.rotateY.set(mx * 20);
    this.rotateX.set(-my * 20);
    this.isTracking.set(true);
  }

  onMouseLeave(): void {
    this.rotateX.set(0);
    this.rotateY.set(0);
    this.isTracking.set(false);
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.showViewer()) this.closeViewer();
  }
}
