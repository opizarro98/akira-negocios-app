import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { Role } from 'src/app/core/auth/auth.models';

export type EmployeeStatus = 'ACTIVO' | 'INACTIVO';

export interface PersonRequest {
  identification: string;
  firstName: string;
  middleName?: string | null;
  lastName: string;
  secondLastName?: string | null;
  landlinePhone?: string | null;
  mobilePhone?: string | null;
  email?: string | null;
  address?: string | null;
  /** Formato yyyy-MM-dd. */
  birthDate?: string | null;
}

/** Cuerpo de POST /employees: persona + empleado + usuario de acceso. */
export interface EmployeeRequest {
  person: PersonRequest;
  position?: string | null;
  salary?: number | null;
  hireDate: string;
  status: EmployeeStatus;
  branchId?: number | null;
  username: string;
  password: string;
  roles: Role[];
}

export interface EmployeeResponse {
  employeeId: number;
  username: string;
  roles: Role[];
}

@Injectable({ providedIn: 'root' })
export class EmployeeService {
  private readonly http = inject(HttpClient);

  create(request: EmployeeRequest): Observable<EmployeeResponse> {
    return this.http.post<EmployeeResponse>(`${environment.apiUrl}/employees`, request);
  }

  personExists(identification: string): Observable<boolean> {
    return this.http.get<boolean>(
      `${environment.apiUrl}/personRest/personExistByIdentification/${encodeURIComponent(identification)}`
    );
  }
}
