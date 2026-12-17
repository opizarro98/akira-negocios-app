import { Component, EventEmitter, Input, Output, ViewEncapsulation, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, NavigationEnd, Router } from '@angular/router';
import { filter, map, startWith } from 'rxjs';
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
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  /** Titulo de la pantalla actual: el "title" de la ruta mas profunda. */
  readonly pageTitle = toSignal(
    this.router.events.pipe(
      filter((e) => e instanceof NavigationEnd),
      startWith(null),
      map(() => {
        let r = this.route.snapshot;
        while (r.firstChild) {
          r = r.firstChild;
        }
        return typeof r.title === 'string' ? r.title : '';
      })
    ),
    { initialValue: '' }
  );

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
