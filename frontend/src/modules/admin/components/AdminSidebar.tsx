import { NavLink } from 'react-router-dom';
import { Building2, LayoutDashboard, MapPinned, Users } from 'lucide-react';

const adminNavItems = [
  { to: '/admin', label: 'Resumen', icon: LayoutDashboard, end: true },
  { to: '/admin/proyectos', label: 'Proyectos', icon: MapPinned },
  { to: '/admin/usuarios', label: 'Usuarios', icon: Users },
];

export function AdminSidebar() {
  return (
    <aside className="admin-sidebar" aria-label="Navegación administrativa">
      <div className="admin-sidebar-brand">
        <span className="brand-mark">T</span>
        <div>
          <strong>Terrum</strong>
          <span>Administración</span>
        </div>
      </div>
      <nav className="admin-nav">
        {adminNavItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink key={item.to} to={item.to} end={item.end}>
              <Icon size={18} />
              {item.label}
            </NavLink>
          );
        })}
      </nav>
      <div className="sidebar-note">
        <Building2 size={18} />
        <span>Gestión interna de proyectos y usuarios.</span>
      </div>
    </aside>
  );
}
