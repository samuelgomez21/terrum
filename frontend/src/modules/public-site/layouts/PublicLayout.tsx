import { useState } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import { ArrowUpRight, Menu, Shield, X } from 'lucide-react';
import { buildWhatsappUrl, publicContactLinks } from '../config/contactLinks';
import { TerrumBrand } from '../../shared/components/TerrumBrand';
import { InstagramBrandIcon, WhatsAppBrandIcon } from '../../shared/components/SocialIcons';

const navItems = [
  { to: '/', label: 'Inicio' },
  { to: '/proyectos', label: 'Proyectos' },
  { to: '/nosotros', label: 'Nosotros' },
  { to: '/contacto', label: 'Contacto' },
];

export function PublicLayout() {
  const [isMenuOpen, setIsMenuOpen] = useState(false);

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
        </nav>
      </header>

      <main className="public-main">
        <Outlet />
      </main>

      <footer className="public-footer">
        <div className="footer-brand-block">
          <TerrumBrand context="public-footer" />
          <p>Proyectos y lotes campestres presentados con claridad, criterio comercial y acompañamiento humano.</p>
        </div>

        <div className="footer-navigation-panel">
          <nav className="footer-link-group" aria-label="Enlaces secundarios">
            <span>Explorar</span>
            <Link to="/proyectos">Proyectos</Link>
            <Link to="/nosotros">Nosotros</Link>
            <Link to="/contacto">Contacto</Link>
          </nav>

          <nav className="footer-link-group footer-social-group" aria-label="Canales sociales">
            <span>Canales</span>
            <a href={buildWhatsappUrl('Hola Terrum, quiero información sobre proyectos campestres.')} target="_blank" rel="noreferrer"><WhatsAppBrandIcon size={16} /> WhatsApp</a>
            <a href={publicContactLinks.instagramUrl} target="_blank" rel="noreferrer"><InstagramBrandIcon size={16} /> Instagram</a>
          </nav>

          <Link className="footer-admin-link" to="/admin/login"><Shield size={15} /> Acceso administrativo <ArrowUpRight size={14} /></Link>
        </div>
      </footer>

      <aside className="floating-contact-actions" aria-label="Accesos rápidos de contacto">
        <a href={publicContactLinks.instagramUrl} target="_blank" rel="noreferrer" aria-label={`Abrir Instagram ${publicContactLinks.instagramLabel}`}>
          <InstagramBrandIcon size={19} />
        </a>
        <a className="floating-whatsapp" href={buildWhatsappUrl('Hola Terrum, quiero conocer proyectos campestres.')} target="_blank" rel="noreferrer" aria-label="Hablar con Terrum por WhatsApp">
          <WhatsAppBrandIcon size={21} />
        </a>
      </aside>
    </div>
  );
}
