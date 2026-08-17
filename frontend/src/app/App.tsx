import { PublicHomePage } from '../modules/public-site/PublicHomePage';
import { AdminDashboard } from '../modules/admin/AdminDashboard';

export function App() {
  if (window.location.pathname.startsWith('/admin')) {
    return <AdminDashboard />;
  }

  return <PublicHomePage />;
}
