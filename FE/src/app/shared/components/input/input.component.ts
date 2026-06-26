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
  @Input() showToggle = false;
  @Output() valueChange = new EventEmitter<string>();

  showPassword = false;

  get inputType(): string {
    if (this.type === 'password' && this.showToggle && this.showPassword) return 'text';
    return this.type;
  }

  get inputClasses(): string {
    const base = 'w-full bg-white border-4 rounded-none py-2 font-inter text-[#232323] outline-none transition-colors';
    const pad  = this.showToggle && this.type === 'password' ? 'pl-3 pr-10' : 'px-3';
    const border = this.error ? 'border-red-500 focus:border-red-500' : 'border-[#232323] focus:border-[#00e3b4]';
    return `${base} ${pad} ${border}`;
  }

  onInput(event: Event): void {
    this.valueChange.emit((event.target as HTMLInputElement).value);
  }

  toggleVisibility(): void {
    this.showPassword = !this.showPassword;
  }
}
