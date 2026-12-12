import { HttpErrorResponse } from '@angular/common/http';

/** Formato de error que devuelve el backend (ApiErrorResponse). */
export interface ApiError {
  endpoint: string;
  message: string;
  timestamp: string;
  statusCode: number;
  fieldErrors?: Record<string, string>;
}

/** Mensaje legible para mostrar al usuario a partir de un error HTTP. */
export function errorMessage(error: unknown, fallback = 'Ocurrio un error inesperado'): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'No se pudo conectar con el servidor';
    }
    const body = error.error as Partial<ApiError> | null;
    if (body?.fieldErrors) {
      const first = Object.values(body.fieldErrors)[0];
      if (first) {
        return first;
      }
    }
    if (body?.message) {
      return body.message;
    }
  }
  return fallback;
}
