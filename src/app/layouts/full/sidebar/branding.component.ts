import { Component } from '@angular/core';
import { RouterModule } from '@angular/router';

@Component({
  selector: 'app-branding',
  imports: [RouterModule],
  template: `
    <a routerLink="/" class="d-flex align-items-center text-decoration-none p-x-12 p-y-16">
      <span class="f-s-20 f-w-700 text-primary">Akira</span>
      <span class="f-s-20 f-w-400 m-l-4">Negocios</span>
    </a>
  `,
})
export class BrandingComponent {}
