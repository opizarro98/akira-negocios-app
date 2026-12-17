import { BreakpointObserver } from '@angular/cdk/layout';
import { Component, OnDestroy, ViewChild, ViewEncapsulation, inject } from '@angular/core';
import { Subscription } from 'rxjs';
import { filter } from 'rxjs/operators';
import { MatSidenav, MatSidenavContent } from '@angular/material/sidenav';
import { NavigationEnd, Router, RouterModule } from '@angular/router';
import { CommonModule } from '@angular/common';
import { NgScrollbarModule } from 'ngx-scrollbar';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { HeaderComponent } from './header/header.component';
import { SidebarComponent } from './sidebar/sidebar.component';
import { AppNavItemComponent } from './sidebar/nav-item/nav-item.component';
import { navItems } from './sidebar/sidebar-data';

/**
 * Debajo de este ancho el menu lateral flota sobre el contenido y se abre con el boton de
 * hamburguesa; desde este ancho queda fijo y siempre abierto. Un solo corte para todo: el boton,
 * el modo del menu y el cierre al elegir una opcion.
 */
const OVERLAY_VIEW = '(max-width: 1023.98px)';

@Component({
  selector: 'app-full',
  imports: [
    RouterModule,
    AppNavItemComponent,
    MaterialModule,
    CommonModule,
    SidebarComponent,
    NgScrollbarModule,
    TablerIconsModule,
    HeaderComponent,
  ],
  templateUrl: './full.component.html',
  styleUrls: [],
  encapsulation: ViewEncapsulation.None,
})
export class FullComponent implements OnDestroy {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly breakpointObserver = inject(BreakpointObserver);

  /** Items visibles segun los roles del usuario. */
  navItems = navItems.filter((item) => !item.roles || this.auth.hasAnyRole(item.roles));

  @ViewChild('leftsidenav') sidenav?: MatSidenav;
  @ViewChild('content', { static: true }) content!: MatSidenavContent;

  /** true: el menu flota sobre el contenido (pantallas pequenas). */
  isOver = this.breakpointObserver.isMatched(OVERLAY_VIEW);

  private readonly subscriptions = new Subscription();

  constructor() {
    this.subscriptions.add(
      this.breakpointObserver.observe(OVERLAY_VIEW).subscribe((state) => {
        this.isOver = state.matches;
        // Al cambiar de tamano el menu vuelve a su estado natural, aunque se haya cerrado antes:
        // abierto en escritorio, cerrado en pantallas pequenas.
        if (this.isOver) {
          this.sidenav?.close();
        } else {
          this.sidenav?.open();
        }
      })
    );

    this.subscriptions.add(
      this.router.events.pipe(filter((event) => event instanceof NavigationEnd)).subscribe(() => {
        this.content.scrollTo({ top: 0 });
      })
    );
  }

  /** Al elegir una opcion en pantallas pequenas el menu se cierra; en escritorio no se toca. */
  closeIfOver(): void {
    if (this.isOver) {
      this.sidenav?.close();
    }
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }
}
