import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { PageEvent } from '@angular/material/paginator';
import { TablerIconsModule } from 'angular-tabler-icons';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { fullName } from 'src/app/shared/person/person.models';
import { CONSUMIDOR_FINAL, Client, ClientService } from './client.service';
import { ClientDialogComponent } from './client-dialog.component';

@Component({
  selector: 'app-clients',
  imports: [ReactiveFormsModule, MaterialModule, TablerIconsModule],
  templateUrl: './clients.component.html',
})
export class ClientsComponent implements OnInit {
  private readonly service = inject(ClientService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly canEdit = inject(AuthService).hasAnyRole(['ADMINISTRADOR', 'VENDEDOR']);
  readonly columns = ['identification', 'name', 'contact', 'credit', 'status', 'actions'];
  readonly fullName = fullName;
  readonly consumidorFinal = CONSUMIDOR_FINAL;

  readonly search = new FormControl('', { nonNullable: true });
  readonly clients = signal<Client[]>([]);
  readonly total = signal(0);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(20);
  readonly includeInactive = signal(false);
  readonly loading = signal(false);

  ngOnInit(): void {
    this.search.valueChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.pageIndex.set(0);
        this.load();
      });
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.search(this.search.value, this.includeInactive(), this.pageIndex(), this.pageSize()).subscribe({
      next: (page) => {
        this.clients.set(page.content);
        this.total.set(page.totalElements);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.notify.error(errorMessage(err, 'No se pudieron cargar los clientes'));
      },
    });
  }

  changePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.load();
  }

  toggleInactive(value: boolean): void {
    this.includeInactive.set(value);
    this.pageIndex.set(0);
    this.load();
  }

  open(client: Client | null = null): void {
    this.dialog
      .open(ClientDialogComponent, { data: client, width: '760px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((saved) => saved && this.load());
  }

  deactivate(client: Client): void {
    if (!confirm(`Desactivar al cliente ${fullName(client.person)}?`)) {
      return;
    }
    this.service.delete(client.clientId).subscribe({
      next: () => {
        this.notify.success('Cliente desactivado');
        this.load();
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudo desactivar el cliente')),
    });
  }
}
