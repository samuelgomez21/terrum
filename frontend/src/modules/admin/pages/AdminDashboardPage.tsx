import { useEffect, useState } from 'react';
import { MapPinned, Users, Building2 } from 'lucide-react';
import { Link } from 'react-router-dom';
import { getAdminDashboard, getAdminProjects } from '../api/adminProjectsApi';
import { getUsers } from '../api/adminUsersApi';
import { useAuth } from '../../shared/auth/authContext';
import type { AdminDashboard, PageResponse, ProjectSummary, UserSummary } from '../../shared/types/domain';
import { FeedbackState } from '../../shared/components/FeedbackState';

export function AdminDashboardPage() {
  const { token, clearSession } = useAuth();
  const [projectsPage, setProjectsPage] = useState<PageResponse<ProjectSummary> | null>(null);
  const [usersPage, setUsersPage] = useState<PageResponse<UserSummary> | null>(null);
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([
      getAdminProjects(token, { page: 0, size: 8 }, clearSession),
      getUsers(token, { page: 0, size: 8 }, clearSession),
      getAdminDashboard(token, clearSession),
    ])
      .then(([projects, users, dashboardData]) => {
        setProjectsPage(projects);
        setUsersPage(users);
        setDashboard(dashboardData);
        setError(null);
      })
      .catch(() => setError('No fue posible cargar los indicadores administrativos.'));
  }, [clearSession, token]);

  const projects = projectsPage?.content ?? [];
  const stats = getProjectStats(projects, usersPage?.totalElements ?? 0, projectsPage?.totalElements ?? projects.length);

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
        <AdminStat icon={<Building2 size={24} />} label="Proyectos" value={dashboard?.totalProjects ?? stats.totalProjects} />
        <AdminStat icon={<MapPinned size={24} />} label="Disponibles" value={dashboard?.availableLots ?? stats.availableLots} />
        <AdminStat icon={<MapPinned size={24} />} label="Reservados" value={dashboard?.reservedLots ?? 0} />
        <AdminStat icon={<MapPinned size={24} />} label="Vendidos" value={dashboard?.soldLots ?? 0} />
        <AdminStat icon={<Users size={24} />} label="Leads nuevos" value={dashboard?.newLeads ?? 0} />
      </section>
      <section className="module-launch-grid">
        <Link to="/admin/proyectos"><MapPinned size={24} /><strong>Proyectos</strong><span>Publica proyectos y controla lotes.</span></Link>
        <Link to="/admin/leads"><Users size={24} /><strong>Leads</strong><span>Gestiona interesados públicos.</span></Link>
        <Link to="/admin/usuarios"><Users size={24} /><strong>Usuarios</strong><span>Gestiona equipo, compradores y roles.</span></Link>
      </section>
    </>
  );
}

function AdminStat({ icon, label, value }: { icon: React.ReactNode; label: string; value: string | number }) {
  return <article className="admin-stat">{icon}<span>{label}</span><strong>{value}</strong></article>;
}

function getProjectStats(projects: ProjectSummary[], totalUsers: number, totalProjects: number) {
  const availableLots = projects.reduce((total, project) => total + project.availableLots, 0);
  const prices = projects.map((project) => project.startingPrice).filter((price) => price > 0);
  return { totalProjects, availableLots, totalUsers, lowestPrice: prices.length > 0 ? Math.min(...prices) : 0 };
}
