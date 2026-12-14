/** Convierte una fecha del datepicker a yyyy-MM-dd sin desfase de zona horaria. */
export function toIsoDate(value: Date | null | undefined): string | null {
  if (!value) {
    return null;
  }
  const month = String(value.getMonth() + 1).padStart(2, '0');
  const day = String(value.getDate()).padStart(2, '0');
  return `${value.getFullYear()}-${month}-${day}`;
}

/** Convierte yyyy-MM-dd a Date local (sin que la zona horaria cambie el dia). */
export function fromIsoDate(value: string | null | undefined): Date | null {
  if (!value) {
    return null;
  }
  const [year, month, day] = value.split('-').map(Number);
  return new Date(year, month - 1, day);
}

/** Convierte cadenas vacias en null para no enviar "" al backend. */
export function blankToNull(value: string | null | undefined): string | null {
  return value && value.trim() ? value.trim() : null;
}
