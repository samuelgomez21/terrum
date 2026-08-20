import { CalendarDays, LogOut, Moon, Sun } from 'lucide-react';
import { Link } from 'react-router-dom';
import { formatToday } from '../../shared/utils/formatters';

type AdminTopbarProps = {
  darkMode: boolean;
  onToggleTheme: () => void;
  onLogout: () => void;
};

export function AdminTopbar({ darkMode, onToggleTheme, onLogout }: AdminTopbarProps) {
  return (
    <header className="admin-topbar">
      <div>
        <span className="eyebrow">Terrum Inversiones</span>
        <strong>Operación inmobiliaria</strong>
      </div>
      <div className="topbar-actions">
        <Link className="public-link" to="/">Sitio público</Link>
        <span className="date-pill"><CalendarDays size={17} /> {formatToday()}</span>
        <button className="theme-toggle" type="button" onClick={onToggleTheme} aria-label="Cambiar tema">
          {darkMode ? <Sun size={18} /> : <Moon size={18} />}
        </button>
        <button className="logout-button compact" type="button" onClick={onLogout}>
          <LogOut size={18} /> Salir
        </button>
      </div>
    </header>
  );
}
