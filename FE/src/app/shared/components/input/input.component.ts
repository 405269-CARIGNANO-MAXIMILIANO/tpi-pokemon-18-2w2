import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-input',
  standalone: true,
  templateUrl: './input.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class InputComponent {
  @Input() type: 'text' | 'password' | 'search' = 'text';
  @Input() label = '';
  @Input() placeholder = '';
  @Input() error = '';
  @Output() valueChange = new EventEmitter<string>();

  get inputClasses(): string {
    const base = 'w-full bg-white border-4 rounded-none px-3 py-2 font-inter text-[#232323] outline-none transition-colors';
    const border = this.error ? 'border-red-500 focus:border-red-500' : 'border-[#232323] focus:border-[#00e3b4]';
    return `${base} ${border}`;
  }

  onInput(event: Event): void {
    this.valueChange.emit((event.target as HTMLInputElement).value);
  }
}
