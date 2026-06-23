import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { Subject, catchError, debounceTime, distinctUntilChanged, of, switchMap, tap } from 'rxjs';
import { ButtonComponent, InputComponent } from '../../shared/components';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-registration-page',
  standalone: true,
  imports: [ButtonComponent, InputComponent],
  templateUrl: './registration.page.html',
  styleUrl: './registration.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class RegistrationPage {
  private readonly router = inject(Router);
  private readonly authService = inject(AuthService);

  username = '';
  email = '';
  password = '';
  readonly loading = signal(false);
  readonly error = signal('');
  readonly usernameAvailable = signal<boolean | null>(null);
  readonly checkingUsername = signal(false);

  private readonly username$ = new Subject<string>();

  constructor() {
    this.username$.pipe(
      debounceTime(400),
      distinctUntilChanged(),
      tap(() => {
        this.checkingUsername.set(true);
        this.usernameAvailable.set(null);
      }),
      switchMap(u =>
        this.authService.checkUsername(u).pipe(catchError(() => of(null)))
      ),
      takeUntilDestroyed()
    ).subscribe(available => {
      this.usernameAvailable.set(available);
      this.checkingUsername.set(false);
    });
  }

  onUsernameChange(value: string): void {
    this.username = value;
    if (value.length >= 3) {
      this.username$.next(value);
    } else {
      this.usernameAvailable.set(null);
      this.checkingUsername.set(false);
    }
  }

  submit(): void {
    if (!this.username || !this.email || !this.password) {
      this.error.set('Completá todos los campos.');
      return;
    }
    if (this.usernameAvailable() === false) {
      this.error.set('El nombre de usuario no está disponible.');
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.authService.register(this.username, this.email, this.password).subscribe({
      next: () => this.router.navigate(['/lobby']),
      error: (err) => {
        this.loading.set(false);
        if (err.status === 400) {
          this.error.set('Usuario o email ya en uso, o datos inválidos.');
        } else {
          this.error.set('Ocurrió un error. Intentá de nuevo.');
        }
      }
    });
  }

  goToLogin(): void {
    this.router.navigate(['/login']);
  }
}
