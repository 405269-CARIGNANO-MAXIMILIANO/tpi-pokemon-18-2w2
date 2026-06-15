import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-registration-page',
  standalone: true,
  templateUrl: './registration.page.html',
  styleUrl: './registration.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class RegistrationPage {}
