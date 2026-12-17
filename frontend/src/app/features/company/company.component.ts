import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { blankToNull } from 'src/app/shared/forms';
import { Branch, CompanyService } from './company.service';
import { BankAccountsComponent } from './bank-accounts.component';

/** Datos de la empresa (para facturas y tickets) y sus sucursales. Solo administradores. */
@Component({
  selector: 'app-company',
  imports: [ReactiveFormsModule, MaterialModule, TablerIconsModule, BankAccountsComponent],
  templateUrl: './company.component.html',
})
export class CompanyComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly service = inject(CompanyService);
  private readonly notify = inject(NotificationService);

  readonly savingCompany = signal(false);
  readonly configured = signal(true);

  readonly companyForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(150)]],
    ruc: ['', [Validators.required, Validators.pattern(/^(\d{10}|\d{13})$/)]],
    address: ['', [Validators.required, Validators.maxLength(150)]],
    conventionalPhone: ['', Validators.pattern(/^\d{6,10}$/)],
    mobilePhone: ['', Validators.pattern(/^\d{10}$/)],
    ivaRate: [15, [Validators.required, Validators.min(0), Validators.max(100)]],
    trackExpiration: [true],
  });

  readonly branches = signal<Branch[]>([]);
  readonly includeInactive = signal(false);
  readonly editingBranch = signal<Branch | null>(null);
  readonly savingBranch = signal(false);
  readonly branchColumns = ['name', 'address', 'phone', 'status', 'actions'];

  readonly branchForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(150)]],
    address: ['', [Validators.required, Validators.maxLength(150)]],
    conventionalPhone: ['', Validators.pattern(/^\d{6,10}$/)],
    mobilePhone: ['', Validators.pattern(/^\d{10}$/)],
  });

  ngOnInit(): void {
    this.service.get().subscribe({
      next: (c) =>
        this.companyForm.patchValue({
          ...c,
          conventionalPhone: c.conventionalPhone ?? '',
          mobilePhone: c.mobilePhone ?? '',
        }),
      error: (err: HttpErrorResponse) => {
        if (err.status === 404) {
          this.configured.set(false);
        } else {
          this.notify.error(errorMessage(err, 'No se pudo cargar la empresa'));
        }
      },
    });
    this.loadBranches();
  }

  saveCompany(): void {
    if (this.companyForm.invalid) {
      this.companyForm.markAllAsTouched();
      return;
    }
    const v = this.companyForm.getRawValue();
    this.savingCompany.set(true);
    this.service
      .save({
        name: v.name.trim(),
        ruc: v.ruc.trim(),
        address: v.address.trim(),
        conventionalPhone: blankToNull(v.conventionalPhone),
        mobilePhone: blankToNull(v.mobilePhone),
        logo: null,
        ivaRate: v.ivaRate,
        trackExpiration: v.trackExpiration,
      })
      .subscribe({
        next: () => {
          this.savingCompany.set(false);
          this.configured.set(true);
          this.notify.success('Datos de la empresa guardados');
        },
        error: (err) => {
          this.savingCompany.set(false);
          this.notify.error(errorMessage(err, 'No se pudo guardar la empresa'));
        },
      });
  }

  loadBranches(): void {
    this.service.branches(this.includeInactive()).subscribe({
      next: (data) => this.branches.set(data),
      error: (err) => this.notify.error(errorMessage(err, 'No se pudieron cargar las sucursales')),
    });
  }

  toggleInactive(value: boolean): void {
    this.includeInactive.set(value);
    this.loadBranches();
  }

  editBranch(branch: Branch): void {
    this.editingBranch.set(branch);
    this.branchForm.setValue({
      name: branch.name,
      address: branch.address,
      conventionalPhone: branch.conventionalPhone ?? '',
      mobilePhone: branch.mobilePhone ?? '',
    });
  }

  cancelBranch(): void {
    this.editingBranch.set(null);
    this.branchForm.reset();
  }

  saveBranch(): void {
    if (this.branchForm.invalid) {
      this.branchForm.markAllAsTouched();
      return;
    }
    const v = this.branchForm.getRawValue();
    const request = {
      name: v.name.trim(),
      address: v.address.trim(),
      conventionalPhone: blankToNull(v.conventionalPhone),
      mobilePhone: blankToNull(v.mobilePhone),
    };
    const current = this.editingBranch();
    const action = current
      ? this.service.updateBranch(current.branchId, request)
      : this.service.createBranch(request);
    this.savingBranch.set(true);
    action.subscribe({
      next: () => {
        this.savingBranch.set(false);
        this.notify.success(current ? 'Sucursal actualizada' : 'Sucursal creada');
        this.cancelBranch();
        this.loadBranches();
      },
      error: (err) => {
        this.savingBranch.set(false);
        this.notify.error(errorMessage(err, 'No se pudo guardar la sucursal'));
      },
    });
  }

  deactivateBranch(branch: Branch): void {
    if (!confirm(`Desactivar la sucursal "${branch.name}"?`)) {
      return;
    }
    this.service.deleteBranch(branch.branchId).subscribe({
      next: () => {
        this.notify.success('Sucursal desactivada');
        this.loadBranches();
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudo desactivar la sucursal')),
    });
  }
}
