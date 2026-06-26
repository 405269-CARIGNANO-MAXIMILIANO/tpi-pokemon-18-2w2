import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';

export interface CardOption {
  id: string;
  label: string;
}

@Component({
  selector: 'app-card-combo',
  standalone: true,
  templateUrl: './card-combo.component.html'
})
export class CardComboComponent implements OnChanges {
  @Input() label = '';
  @Input() placeholder = '';
  @Input() options: CardOption[] = [];
  @Input() loading = false;
  /** Abre el dropdown automáticamente ni bien hay opciones disponibles (sin necesidad de escribir). */
  @Input() autoOpen = false;
  @Output() valueChange = new EventEmitter<string>();
  @Output() searchChange = new EventEmitter<string>();

  searchText = '';
  isOpen = false;
  private hasSelection = false;

  onInput(event: Event): void {
    this.searchText = (event.target as HTMLInputElement).value;
    this.hasSelection = false;
    this.valueChange.emit('');
    this.searchChange.emit(this.searchText);
    this.isOpen = true;
  }

  onFocus(): void {
    if (!this.hasSelection) this.isOpen = true;
  }

  onBlur(): void {
    setTimeout(() => { this.isOpen = false; }, 200);
  }

  select(option: CardOption): void {
    this.searchText = option.label;
    this.hasSelection = true;
    this.valueChange.emit(option.id);
    this.isOpen = false;
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['options'] && !this.hasSelection) {
      if (this.autoOpen && this.options.length > 0) {
        this.isOpen = true;
      } else if (this.searchText) {
        this.isOpen = this.options.length > 0;
      }
    }
  }

  reset(): void {
    this.searchText = '';
    this.hasSelection = false;
    this.isOpen = false;
  }
}
