import { Component, EventEmitter, Input, Output, ViewEncapsulation, inject } from '@angular/core';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { ROLE_LABELS, Role } from 'src/app/core/auth/auth.models';

@Component({
  selector: 'app-header',
  imports: [TablerIconsModule, MaterialModule],
  templateUrl: './header.component.html',
  encapsulation: ViewEncapsulation.None,
})
export class HeaderComponent {
  @Input() showToggle = true;
  @Input() toggleChecked = false;
  @Output() toggleMobileNav = new EventEmitter<void>();

  private readonly auth = inject(AuthService);
  readonly session = this.auth.session;

  roleLabels(roles: Role[]): string {
    return roles.map((role) => ROLE_LABELS[role]).join(', ');
  }

  initials(fullName: string): string {
    return fullName
      .split(' ')
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0].toUpperCase())
      .join('');
  }

  logout(): void {
    this.auth.logout();
  }
}
