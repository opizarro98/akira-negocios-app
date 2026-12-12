import { Role } from 'src/app/core/auth/auth.models';

export interface NavItem {
  displayName?: string;
  iconName?: string;
  navCap?: string;
  route?: string;
  children?: NavItem[];
  chip?: boolean;
  chipContent?: string;
  chipClass?: string;
  external?: boolean;
  /** Si se define, el item solo se muestra a usuarios con alguno de estos roles. */
  roles?: Role[];
}
