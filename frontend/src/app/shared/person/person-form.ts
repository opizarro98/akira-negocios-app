import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { blankToNull, fromIsoDate, toIsoDate } from '../forms';
import { PersonRequest, PersonResponse } from './person.models';

export type PersonForm = FormGroup<{
  identification: FormControl<string>;
  firstName: FormControl<string>;
  middleName: FormControl<string>;
  lastName: FormControl<string>;
  secondLastName: FormControl<string>;
  landlinePhone: FormControl<string>;
  mobilePhone: FormControl<string>;
  email: FormControl<string>;
  address: FormControl<string>;
  birthDate: FormControl<Date | null>;
}>;

/** Grupo de formulario con las mismas validaciones que PersonRequest en el backend. */
export function buildPersonForm(fb: FormBuilder): PersonForm {
  return fb.nonNullable.group({
    identification: ['', [Validators.required, Validators.maxLength(15)]],
    firstName: ['', [Validators.required, Validators.maxLength(50)]],
    middleName: ['', Validators.maxLength(50)],
    lastName: ['', [Validators.required, Validators.maxLength(50)]],
    secondLastName: ['', Validators.maxLength(50)],
    landlinePhone: ['', Validators.pattern(/^\d{6,10}$/)],
    mobilePhone: ['', Validators.pattern(/^\d{10}$/)],
    email: ['', [Validators.email, Validators.maxLength(100)]],
    address: ['', Validators.maxLength(150)],
    birthDate: fb.control<Date | null>(null),
  });
}

export function patchPersonForm(form: PersonForm, person: PersonResponse): void {
  form.patchValue({
    identification: person.identification,
    firstName: person.firstName,
    middleName: person.middleName ?? '',
    lastName: person.lastName,
    secondLastName: person.secondLastName ?? '',
    landlinePhone: person.landlinePhone ?? '',
    mobilePhone: person.mobilePhone ?? '',
    email: person.email ?? '',
    address: person.address ?? '',
    birthDate: fromIsoDate(person.birthDate),
  });
}

export function toPersonRequest(form: PersonForm): PersonRequest {
  const v = form.getRawValue();
  return {
    identification: v.identification.trim(),
    firstName: v.firstName.trim(),
    middleName: blankToNull(v.middleName),
    lastName: v.lastName.trim(),
    secondLastName: blankToNull(v.secondLastName),
    landlinePhone: blankToNull(v.landlinePhone),
    mobilePhone: blankToNull(v.mobilePhone),
    email: blankToNull(v.email),
    address: blankToNull(v.address),
    birthDate: toIsoDate(v.birthDate),
  };
}
