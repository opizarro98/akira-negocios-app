export type PersonType = 'CLIENTE' | 'EMPLEADO' | 'PROVEEDOR';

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

export interface PersonResponse extends PersonRequest {
  personId: number;
  type: PersonType;
}

export function fullName(person: Pick<PersonRequest, 'firstName' | 'lastName' | 'secondLastName'>): string {
  return [person.firstName, person.lastName, person.secondLastName].filter(Boolean).join(' ');
}
