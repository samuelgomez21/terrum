import { Navigate, Route, Routes } from 'react-router-dom';
import { ProtectedRoute } from '../modules/shared/auth/ProtectedRoute';
import { PublicLayout } from '../modules/public-site/layouts/PublicLayout';
import { PublicHomePage } from '../modules/public-site/pages/PublicHomePage';
import { ProjectCatalogPage } from '../modules/public-site/pages/ProjectCatalogPage';
import { ProjectDetailPage } from '../modules/public-site/pages/ProjectDetailPage';
import { ProjectLotsPage } from '../modules/public-site/pages/ProjectLotsPage';
import { ContactPage } from '../modules/public-site/pages/ContactPage';
import { AboutPage } from '../modules/public-site/pages/AboutPage';
import { AdminLoginPage } from '../modules/admin/pages/AdminLoginPage';
import { AdminLayout } from '../modules/admin/layouts/AdminLayout';
import { AdminDashboardPage } from '../modules/admin/pages/AdminDashboardPage';
import { AdminProjectsPage } from '../modules/admin/pages/AdminProjectsPage';
import { AdminProjectCreatePage } from '../modules/admin/pages/AdminProjectCreatePage';
import { AdminProjectDetailPage } from '../modules/admin/pages/AdminProjectDetailPage';
import { AdminProjectLotsPage } from '../modules/admin/pages/AdminProjectLotsPage';
import { AdminLeadsPage } from '../modules/admin/pages/AdminLeadsPage';
import { AdminUsersPage } from '../modules/admin/pages/AdminUsersPage';

export function App() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route index element={<PublicHomePage />} />
        <Route path="proyectos" element={<ProjectCatalogPage />} />
        <Route path="proyectos/:slug" element={<ProjectDetailPage />} />
        <Route path="proyectos/:slug/lotes" element={<ProjectLotsPage />} />
        <Route path="contacto" element={<ContactPage />} />
        <Route path="nosotros" element={<AboutPage />} />
      </Route>

      <Route path="admin/login" element={<AdminLoginPage />} />
      <Route element={<ProtectedRoute />}>
        <Route path="admin" element={<AdminLayout />}>
          <Route index element={<AdminDashboardPage />} />
          <Route path="proyectos" element={<AdminProjectsPage />} />
          <Route path="proyectos/nuevo" element={<AdminProjectCreatePage />} />
          <Route path="proyectos/:id" element={<AdminProjectDetailPage />} />
          <Route path="proyectos/:id/lotes" element={<AdminProjectLotsPage />} />
          <Route path="leads" element={<AdminLeadsPage />} />
          <Route path="usuarios" element={<AdminUsersPage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
