import { useEffect, useState } from 'react';
import { MapPinned, Users, Building2 } from 'lucide-react';
import { Link } from 'react-router-dom';
import { getAdminDashboard } from '../api/adminProjectsApi';
import { useAuth } from '../../shared/auth/authContext';
import type { AdminDashboard } from '../../shared/types/domain';
import { FeedbackState } from '../../shared/components/FeedbackState';

export function AdminDashboardPage() {
  const { token, clearSession } = useAuth();
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    getAdminDashboard(token, clearSession)
      .then((dashboardData) => {
        setDashboard(dashboardData);
        setError(null);
      })
      .catch(() => setError('No fue posible cargar los indicadores administrativos.'));
  }, [clearSession, token]);

  return (
    <>
      <section className="admin-header">
        <div>
          <span className="eyebrow">Resumen</span>
          <h1>Centro de control Terrum</h1>
          <p>Indicadores principales y accesos rápidos a la operación actual.</p>
        </div>
      </section>
      {error && <FeedbackState tone="error" title="Error de carga" description={error} />}
      <section className="admin-stats" aria-label="Indicadores principales">
        <AdminStat icon={<Building2 size={24} />} label="Proyectos" value={dashboard?.totalProjects ?? '—'} />
        <AdminStat icon={<MapPinned size={24} />} label="Lotes disponibles" value={dashboard?.availableLots ?? '—'} />
        <AdminStat icon={<MapPinned size={24} />} label="Reservados" value={dashboard?.reservedLots ?? 0} />
        <AdminStat icon={<MapPinned size={24} />} label="Vendidos" value={dashboard?.soldLots ?? 0} />
        <AdminStat icon={<Users size={24} />} label="Leads nuevos" value={dashboard?.newLeads ?? 0} />
      </section>
      <section className="module-launch-grid">
        <Link to="/admin/proyectos/nuevo"><MapPinned size={24} /><strong>Nuevo proyecto</strong><span>Crea información, lotes y multimedia del proyecto.</span></Link>
        <Link to="/admin/leads"><Users size={24} /><strong>Ver interesados</strong><span>Gestiona leads nuevos y seguimiento comercial.</span></Link>
        <Link to="/admin/usuarios"><Users size={24} /><strong>Usuarios</strong><span>Gestiona equipo, compradores y roles.</span></Link>
      </section>
    </>
  );
}

function AdminStat({ icon, label, value }: { icon: React.ReactNode; label: string; value: string | number }) {
  return <article className="admin-stat">{icon}<span>{label}</span><strong>{value}</strong></article>;
}
