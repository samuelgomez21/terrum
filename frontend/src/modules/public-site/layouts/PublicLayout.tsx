import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import { ArrowUpRight, Heart, Menu, X } from 'lucide-react';
import { shouldShowInstagramContact, shouldShowWhatsappContact } from '../config/contactLinks';
import { TerrumBrand } from '../../shared/components/TerrumBrand';
import { getFavorites, onPublicPreferencesChange } from '../utils/publicPreferences';
import { SocialContactAction } from '../components/SocialContactAction';

const navItems = [
  { to: '/', label: 'Encontrar propiedad' },
  { to: '/proyectos', label: 'Proyectos' },
  { to: '/contacto', label: 'Contacto' },
];

export function PublicLayout() {
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const [favoritesCount, setFavoritesCount] = useState(() => getFavorites().length);

  useEffect(() => onPublicPreferencesChange(() => setFavoritesCount(getFavorites().length)), []);

  return (
    <div className="public-shell">
      <header className="public-header">
        <Link className="brand" to="/" aria-label="Terrum Inversiones inicio" onClick={() => setIsMenuOpen(false)}>
          <TerrumBrand context="public-header" />
        </Link>

        <button
          className="mobile-menu-button"
          type="button"
          aria-expanded={isMenuOpen}
          aria-controls="public-navigation"
          onClick={() => setIsMenuOpen((current) => !current)}
        >
          {isMenuOpen ? <X size={20} /> : <Menu size={20} />}
          <span>Menú</span>
        </button>

        <nav className={`public-nav ${isMenuOpen ? 'open' : ''}`} id="public-navigation" aria-label="Navegación pública">
          {navItems.map((item) => (
            <NavLink key={item.to} to={item.to} onClick={() => setIsMenuOpen(false)}>
              {item.label}
            </NavLink>
          ))}
          {favoritesCount > 0 && <NavLink to="/favoritos" onClick={() => setIsMenuOpen(false)}>Guardados ({favoritesCount})</NavLink>}
        </nav>
      </header>

      <main className="public-main">
        <Outlet />
      </main>

      <footer className="public-footer">
        <div className="footer-brand-block">
          <TerrumBrand context="public-footer" />
          <strong>Tierra, paisaje e inversión con criterio.</strong>
          <p>Oportunidades campestres reales, presentadas con claridad para decidir mejor.</p>
        </div>

        <div className="footer-navigation-panel">
          <nav className="footer-link-group" aria-label="Enlaces secundarios">
            <span>Explorar</span>
            <Link to="/">Encontrar propiedad</Link>
            <Link to="/proyectos">Proyectos</Link>
            <Link to="/contacto">Contacto</Link>
            {favoritesCount > 0 && <Link to="/favoritos">Guardados ({favoritesCount})</Link>}
          </nav>

          {(shouldShowWhatsappContact || shouldShowInstagramContact || favoritesCount > 0) && (
            <nav className="footer-link-group footer-social-group" aria-label="Canales sociales">
              <span>Contacto / redes</span>
              <SocialContactAction kind="whatsapp" message="Hola Terrum, quiero información sobre proyectos campestres." className="footer-social-link">WhatsApp</SocialContactAction>
              <SocialContactAction kind="instagram" className="footer-social-link">Instagram</SocialContactAction>
              {favoritesCount > 0 && <Link to="/favoritos"><Heart size={16} /> Guardados ({favoritesCount})</Link>}
            </nav>
          )}
        </div>
        <div className="footer-bottom-line">
          <span>© Terrum</span>
          <Link to="/admin/login">Acceso administrativo <ArrowUpRight size={14} /></Link>
        </div>
      </footer>

      {(shouldShowInstagramContact || shouldShowWhatsappContact) && <aside className="floating-contact-actions" aria-label="Accesos rápidos de contacto">
        <SocialContactAction kind="instagram" className="floating-social-preview">Instagram</SocialContactAction>
        <SocialContactAction kind="whatsapp" message="Hola Terrum, quiero conocer proyectos campestres." className="floating-social-preview floating-whatsapp">WhatsApp</SocialContactAction>
      </aside>}
    </div>
  );
}
