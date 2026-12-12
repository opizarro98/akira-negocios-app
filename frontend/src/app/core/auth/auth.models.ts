export type Role = 'ADMINISTRADOR' | 'VENDEDOR' | 'BODEGUERO';

export const ROLE_LABELS: Record<Role, string> = {
  ADMINISTRADOR: 'Administrador',
  VENDEDOR: 'Vendedor',
  BODEGUERO: 'Bodeguero',
};

export interface LoginRequest {
  username: string;
  password: string;
}

/** Respuesta de POST /auth/login. */
export interface AuthResponse {
  token: string;
  expiresInMs: number;
  username: string;
  fullName: string;
  roles: Role[];
  branchId: number | null;
  branchName: string | null;
}

/** Sesion guardada en el navegador. */
export interface Session {
  token: string;
  expiresAt: number;
  username: string;
  fullName: string;
  roles: Role[];
  branchId: number | null;
  branchName: string | null;
}
