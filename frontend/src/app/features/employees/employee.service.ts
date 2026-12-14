import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { Role } from 'src/app/core/auth/auth.models';
import { PersonRequest, PersonResponse } from 'src/app/shared/person/person.models';

export type EmployeeStatus = 'ACTIVO' | 'INACTIVO';

interface EmployeeData {
  person: PersonRequest;
  position?: string | null;
  salary?: number | null;
  /** yyyy-MM-dd */
  hireDate: string;
  status: EmployeeStatus;
  branchId?: number | null;
  roles: Role[];
}

/** POST /employees: persona + empleado + usuario de acceso. */
export interface EmployeeRequest extends EmployeeData {
  username: string;
  password: string;
}

/** PUT /employees/{id}: el usuario y la contrasena se cambian aparte. */
export type EmployeeUpdateRequest = EmployeeData;

export interface Employee {
  employeeId: number;
  position: string | null;
  salary: number | null;
  hireDate: string;
  status: EmployeeStatus;
  active: boolean;
  branchId: number | null;
  branchName: string | null;
  username: string | null;
  roles: Role[];
  person: PersonResponse;
}

@Injectable({ providedIn: 'root' })
export class EmployeeService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/employees`;

  findAll(): Observable<Employee[]> {
    return this.http.get<Employee[]>(this.url);
  }

  create(request: EmployeeRequest): Observable<Employee> {
    return this.http.post<Employee>(this.url, request);
  }

  update(id: number, request: EmployeeUpdateRequest): Observable<Employee> {
    return this.http.put<Employee>(`${this.url}/${id}`, request);
  }

  deactivate(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  resetPassword(id: number, newPassword: string): Observable<void> {
    return this.http.put<void>(`${this.url}/${id}/password`, { newPassword });
  }
}
