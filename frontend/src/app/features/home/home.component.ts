import { Component, inject } from '@angular/core';
import { RouterModule } from '@angular/router';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { ROLE_LABELS } from 'src/app/core/auth/auth.models';

@Component({
  selector: 'app-home',
  imports: [MaterialModule, RouterModule],
  template: `
    @if (session(); as s) {
    <mat-card class="cardWithShadow">
      <mat-card-content class="p-24">
        <h4 class="f-s-20 f-w-600 m-b-8">Hola, {{ s.fullName }}</h4>
        <p class="f-s-14 text-muted m-b-0">
          {{ rolesText() }}
          @if (s.branchName) { · Sucursal {{ s.branchName }} } @else { · Sin sucursal asignada }
        </p>
      </mat-card-content>
    </mat-card>
    <mat-card class="cardWithShadow">
      <mat-card-content class="p-24">
        <h5 class="f-s-16 f-w-600 m-b-12">Accesos rapidos</h5>
        <div class="d-flex gap-12 flex-wrap">
          <a mat-stroked-button routerLink="/productos">Productos</a>
          <a mat-stroked-button routerLink="/inventario">Inventario</a>
          <a mat-stroked-button routerLink="/clientes">Clientes</a>
          @if (isAdmin()) {
          <a mat-stroked-button routerLink="/empleados">Empleados</a>
          <a mat-stroked-button routerLink="/empresa">Empresa y sucursales</a>
          }
        </div>
      </mat-card-content>
    </mat-card>
    }
  `,
})
export class HomeComponent {
  private readonly auth = inject(AuthService);
  readonly session = this.auth.session;

  rolesText(): string {
    return (this.session()?.roles ?? []).map((role) => ROLE_LABELS[role]).join(', ');
  }

  isAdmin(): boolean {
    return this.auth.hasAnyRole(['ADMINISTRADOR']);
  }
}
