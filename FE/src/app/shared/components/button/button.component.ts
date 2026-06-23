import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { LoadingSpinnerComponent } from '../loading-spinner/loading-spinner.component';

@Component({
  selector: 'app-button',
  standalone: true,
  imports: [LoadingSpinnerComponent],
  templateUrl: './button.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ButtonComponent {
  @Input() variant: 'primary' | 'secondary' | 'ghost' | 'danger' = 'primary';
  @Input() disabled = false;
  @Input() loading = false;
  @Input() size: 'sm' | 'md' | 'lg' = 'md';
  @Output() clicked = new EventEmitter<void>();

  private readonly variantClasses: Record<string, string> = {
    primary:   'bg-[#00e3b4] text-[#232323] hover:brightness-60',
    secondary: 'bg-[#f8c52c] text-[#232323] hover:brightness-60',
    ghost:     'bg-transparent hover:bg-[#b2ffe3] text-[#232323]',
    danger:    'bg-red-500 text-white hover:bg-red-600'
  };

  private readonly sizeClasses: Record<string, string> = {
    sm: 'w-32 text-xs',
    md: 'w-40 text-sm',
    lg: 'w-48 text-base'
  };

  get classes(): string {
    const base = 'font-press-start border-2 rounded-s border-[#232323] shadow-[5px_3px_1px_#000000a3] px-4 py-2 flex justify-center gap-2 transition-all cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed';
    return `${base} ${this.variantClasses[this.variant]} ${this.sizeClasses[this.size]}`;
  }

  onClick(): void {
    if (!this.disabled && !this.loading) this.clicked.emit();
  }
}
