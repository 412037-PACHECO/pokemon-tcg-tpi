import { HttpErrorResponse } from '@angular/common/http';

export function apiErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const serverMessage = typeof error.error?.message === 'string' ? error.error.message : null;
    return serverMessage ?? `Error ${error.status}: ${error.statusText || 'falló la operación'}`;
  }
  return 'Ocurrió un error inesperado.';
}
