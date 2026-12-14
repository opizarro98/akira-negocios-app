import { Component, EventEmitter, Input, Output, ViewEncapsulation, inject } from '@angular/core';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { ROLE_LABELS, Role } from 'src/app/core/auth/auth.models';
import { MatDialog } from '@angular/material/dialog';
import { PasswordDialogComponent, PasswordDialogData } from 'src/app/shared/password/password-dialog.component';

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
  private readonly dialog = inject(MatDialog);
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

  changePassword(): void {
    const data: PasswordDialogData = {
      title: 'Cambiar mi contrasena',
      askCurrent: true,
      submit: (currentPassword, newPassword) => this.auth.changePassword(currentPassword, newPassword),
    };
    this.dialog.open(PasswordDialogComponent, { data, width: '420px', maxWidth: '95vw' });
  }

  logout(): void {
    this.auth.logout();
  }
}
