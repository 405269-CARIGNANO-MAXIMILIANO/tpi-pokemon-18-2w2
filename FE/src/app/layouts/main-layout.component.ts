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
    <div class="flex flex-col bg-gradient-to-b from-[#F5EBA8] to-[#60DCFC] overflow-hidden">
      <div class="flex-1 flex flex-row gap-6 p-6 min-h-screen">
        <aside class="flex-none flex flex-col h-screen">
          <app-side-bar (logout)="onLogout()" />
        </aside>
        <main class="flex-1 overflow-y-auto min-w-0 flex flex-col">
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
