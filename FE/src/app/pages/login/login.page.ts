import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ButtonComponent, InputComponent } from '../../shared/components';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login-page',
  standalone: true,
  imports: [ButtonComponent, InputComponent],
  templateUrl: './login.page.html',
  styleUrl: './login.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class LoginPage {
  private readonly router = inject(Router);
  private readonly authService = inject(AuthService);

  identifier = '';
  password = '';
  readonly loading = signal(false);
  readonly error = signal('');

  submit(): void {
    if (!this.identifier || !this.password) {
      this.error.set('Completá todos los campos.');
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.authService.login(this.identifier, this.password).subscribe({
      next: () => this.router.navigate(['/lobby']),
      error: (err) => {
        this.loading.set(false);
        if (err.status === 401) {
          this.error.set('Credenciales incorrectas.');
        } else if (err.status === 404) {
          this.error.set('Usuario no encontrado.');
        } else {
          this.error.set('Ocurrió un error. Intentá de nuevo.');
        }
      }
    });
  }

  goToRegister(): void {
    this.router.navigate(['/register']);
  }
}
