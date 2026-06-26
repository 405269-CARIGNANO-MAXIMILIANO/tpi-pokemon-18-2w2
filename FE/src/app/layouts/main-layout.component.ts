import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { SideBarComponent } from '../shared/components/side-bar/side-bar.component';
import { AuthService } from '../core/services/auth.service';
import { Footer } from '../shared/components/footer/footer';

@Component({
  selector: 'app-main-layout',
  standalone: true,
  imports: [RouterOutlet, SideBarComponent, Footer],
  template: `
    <div class="flex flex-col h-full bg-gradient-to-b from-[#F5EBA8] to-[#60DCFC]">
      <div class="flex-1 flex flex-col md:flex-row p-6">
        <aside class="flex-none flex flex-col">
          <app-side-bar class="flex-1" (logout)="onLogout()" />
        </aside>
        <main class="flex-1 overflow-auto">
          <router-outlet />
        </main>
      </div>
      <app-footer/>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class MainLayoutComponent {
  private readonly authService = inject(AuthService);

  onLogout(): void {
    this.authService.logout();
  }
}
