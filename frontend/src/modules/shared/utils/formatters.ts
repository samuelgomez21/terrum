import type { LeadStatus, LotStatus, ProjectStatus, UserRole } from '../types/domain';

export function formatCurrency(value: number) {
  return new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 }).format(value);
}

export function formatToday() {
  return new Intl.DateTimeFormat('es-CO', { dateStyle: 'medium' }).format(new Date());
}

export function getProjectStatusLabel(status: ProjectStatus) {
  return { ACTIVE: 'Activo', PLANNED: 'Planeado', SOLD_OUT: 'Vendido' }[status];
}

export function getLotStatusLabel(status: LotStatus) {
  return { AVAILABLE: 'Disponible', RESERVED: 'Reservado', SOLD: 'Vendido' }[status];
}

export function getRoleLabel(role: UserRole) {
  return { SUPER_ADMIN: 'Superadmin', ADMIN_TERRUM: 'Admin', VENDEDOR: 'Vendedor', COMPRADOR: 'Comprador' }[role];
}

export function getLeadStatusLabel(status: LeadStatus) {
  return { NEW: 'Nuevo', CONTACTED: 'Contactado', INTERESTED: 'Interesado', DISCARDED: 'Descartado' }[status];
}

export function isValidUserRole(role: string): role is UserRole {
  return ['SUPER_ADMIN', 'ADMIN_TERRUM', 'VENDEDOR', 'COMPRADOR'].includes(role);
}
