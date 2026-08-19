import {
  BellIcon,
  BriefcaseIcon,
  BuildingLibraryIcon,
  ClipboardDocumentListIcon,
  DocumentTextIcon,
  HomeIcon,
  MagnifyingGlassIcon,
  ShieldCheckIcon,
  UserCircleIcon,
  UsersIcon,
} from '@heroicons/react/24/outline';
import type { ComponentType, SVGProps } from 'react';
import type { TranslationKey } from '@/i18n/translations';
import type { RoleCode } from '@/types';

export interface NavItem {
  to: string;
  labelKey: TranslationKey;
  icon: ComponentType<SVGProps<SVGSVGElement>>;
  /** Roles that see this entry. */
  roles: RoleCode[];
  /** Marks active only on an exact path match, for index routes. */
  exact?: boolean;
}

const ALL_ROLES: RoleCode[] = [
  'SUPER_ADMIN',
  'CITIZEN',
  'POLICE_OFFICER',
  'INVESTIGATOR',
  'JUDGE',
  'PROSECUTOR',
  'PRISON_ADMIN',
  'PRISON_OFFICER',
];

/**
 * The sidebar, declared once.
 *
 * This is presentation only. Hiding a link a role cannot use keeps the interface
 * honest, but it is not a security boundary — the backend rejects the call
 * regardless, and `RequireRole` guards the route itself.
 */
export const NAV_ITEMS: NavItem[] = [
  { to: '/', labelKey: 'nav.dashboard', icon: HomeIcon, roles: ALL_ROLES, exact: true },

  {
    to: '/reports',
    labelKey: 'nav.myReports',
    icon: DocumentTextIcon,
    roles: ['CITIZEN'],
  },
  {
    to: '/reports',
    labelKey: 'nav.reports',
    icon: DocumentTextIcon,
    roles: ['SUPER_ADMIN', 'POLICE_OFFICER', 'INVESTIGATOR', 'JUDGE', 'PROSECUTOR'],
  },

  {
    to: '/investigations',
    labelKey: 'nav.investigations',
    icon: MagnifyingGlassIcon,
    roles: ['SUPER_ADMIN', 'POLICE_OFFICER', 'INVESTIGATOR', 'JUDGE', 'PROSECUTOR'],
  },

  {
    to: '/cases',
    labelKey: 'nav.cases',
    icon: BuildingLibraryIcon,
    roles: ['SUPER_ADMIN', 'JUDGE', 'PROSECUTOR'],
  },

  {
    to: '/prisoners',
    labelKey: 'nav.prisoners',
    icon: BriefcaseIcon,
    roles: ['SUPER_ADMIN', 'PRISON_ADMIN', 'PRISON_OFFICER'],
  },

  { to: '/notifications', labelKey: 'nav.notifications', icon: BellIcon, roles: ALL_ROLES },

  { to: '/users', labelKey: 'nav.users', icon: UsersIcon, roles: ['SUPER_ADMIN'] },
  {
    to: '/audit-logs',
    labelKey: 'nav.auditLogs',
    icon: ClipboardDocumentListIcon,
    roles: ['SUPER_ADMIN'],
  },

  { to: '/profile', labelKey: 'nav.profile', icon: UserCircleIcon, roles: ALL_ROLES },
];

export const BRAND_ICON = ShieldCheckIcon;

export function navItemsFor(roles: RoleCode[]): NavItem[] {
  // A user can hold several roles; `to` is deduplicated so "Reports" cannot appear
  // twice for someone who is both a citizen and an officer.
  const seen = new Set<string>();
  return NAV_ITEMS.filter((item) => {
    if (!item.roles.some((role) => roles.includes(role))) {
      return false;
    }
    if (seen.has(item.to)) {
      return false;
    }
    seen.add(item.to);
    return true;
  });
}
