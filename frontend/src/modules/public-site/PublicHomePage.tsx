import { useEffect, useState, type FormEvent } from 'react';
import {
  ArrowRight,
  BarChart3,
  Building2,
  CheckCircle2,
  ClipboardList,
  FileText,
  Landmark,
  LockKeyhole,
  MapPinned,
  ShieldCheck,
  UserPlus,
  Users,
} from 'lucide-react';
import { getPublicProjects, login, registerBuyer, type ProjectSummary } from './projectCatalogApi';

const highlights = [
  {
    title: 'Proyectos campestres',
    description: 'Información clara de parcelaciones, lotes, disponibilidad y precios por etapa.',
    icon: MapPinned,
  },
  {
    title: 'Trazabilidad comercial',
    description: 'Seguimiento completo desde el primer contacto hasta la venta final.',
    icon: BarChart3,
  },
  {
    title: 'Gestión segura',
    description: 'Roles, permisos y autenticación en dos pasos para proteger la operación.',
    icon: ShieldCheck,
  },
];

const modules = [
  {
    title: 'Proyectos y lotes',
    description: 'Publicación de proyectos, disponibilidad, precios, áreas y estados comerciales.',
    icon: MapPinned,
  },
  {
    title: 'Clientes y compradores',
    description: 'Registro ordenado de interesados, contactos, historial y seguimiento comercial.',
    icon: Users,
  },
  {
    title: 'Reservas y ventas',
    description: 'Control del avance desde separación del lote hasta cierre de venta.',
    icon: ClipboardList,
  },
  {
    title: 'Pagos y cartera',
    description: 'Seguimiento de valores, comprobantes, saldos y fechas importantes.',
    icon: Landmark,
  },
  {
    title: 'Documentos',
    description: 'Contratos, soportes y archivos asociados a cada cliente o venta.',
    icon: FileText,
  },
  {
    title: 'Seguridad',
    description: 'Inicio de sesión con JWT, roles administrativos y endpoints protegidos.',
    icon: LockKeyhole,
  },
];

const steps = [
  'El cliente revisa proyectos y lotes disponibles.',
  'El vendedor registra seguimiento, reserva y documentos.',
  'Administración valida pagos, estados y cierre de venta.',
];

export function PublicHomePage() {
  const [projects, setProjects] = useState<ProjectSummary[]>([]);
  const [isLoadingProjects, setIsLoadingProjects] = useState(true);
  const [projectError, setProjectError] = useState<string | null>(null);
  const [email, setEmail] = useState('superadmin@terrum.local');
  const [password, setPassword] = useState('SuperAdmin123*');
  const [loginStatus, setLoginStatus] = useState<'idle' | 'loading' | 'success' | 'error'>('idle');
  const [loginMessage, setLoginMessage] = useState('');
  const [buyerName, setBuyerName] = useState('');
  const [buyerEmail, setBuyerEmail] = useState('');
  const [buyerPassword, setBuyerPassword] = useState('');
  const [registerStatus, setRegisterStatus] = useState<'idle' | 'loading' | 'success' | 'error'>('idle');
  const [registerMessage, setRegisterMessage] = useState('');

  useEffect(() => {
    let isMounted = true;

    getPublicProjects()
      .then((data) => {
        if (isMounted) {
          setProjects(data);
          setProjectError(null);
        }
      })
      .catch(() => {
        if (isMounted) {
          setProjectError('Levanta el backend para consultar proyectos y lotes reales.');
        }
      })
      .finally(() => {
        if (isMounted) {
          setIsLoadingProjects(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, []);

  async function handleLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoginStatus('loading');
    setLoginMessage('Validando credenciales...');

    try {
      const response = await login(email, password);
      localStorage.setItem('terrum_access_token', response.accessToken);
      setLoginStatus('success');
      setLoginMessage('Sesión iniciada. El token quedó guardado para el panel administrativo.');
    } catch {
      setLoginStatus('error');
      setLoginMessage('No se pudo iniciar sesión. Revisa el correo y la contraseña.');
    }
  }

  async function handleBuyerRegister(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setRegisterStatus('loading');
    setRegisterMessage('Creando cuenta de comprador...');

    try {
      await registerBuyer({ fullName: buyerName, email: buyerEmail, password: buyerPassword });
      setBuyerName('');
      setBuyerEmail('');
      setBuyerPassword('');
      setRegisterStatus('success');
      setRegisterMessage('Cuenta creada. Ya puedes iniciar sesión cuando el panel de comprador esté habilitado.');
    } catch {
      setRegisterStatus('error');
      setRegisterMessage('No se pudo crear la cuenta. Revisa si el correo ya está registrado.');
    }
  }

  return (
    <main className="site-shell">
      <header className="site-header">
        <a className="brand" href="/" aria-label="Terrum inicio">
          <span className="brand-mark">T</span>
          <span>Terrum</span>
        </a>
        <nav className="nav-links" aria-label="Navegación principal">
          <a href="#proyectos">Proyectos</a>
          <a href="#modulos">Módulos</a>
          <a href="#login">Ingresar</a>
        </nav>
        <div className="header-actions">
          <a className="login-link" href="/admin">Iniciar sesión</a>
          <a className="register-link" href="#registro">Registrarse</a>
        </div>
      </header>

      <section className="hero-section">
        <div className="hero-copy">
          <span className="eyebrow">Quimbaya, Quindío</span>
          <h1>Una plataforma inmobiliaria seria para proyectos campestres de alto valor.</h1>
          <p>
            Terrum centraliza proyectos, lotes, compradores, reservas, ventas, pagos,
            documentos y trazabilidad comercial en una sola solución profesional.
          </p>
          <div className="hero-actions">
            <a className="primary-action" href="#proyectos">
              Ver proyectos <ArrowRight size={18} />
            </a>
            <a className="secondary-action" href="/admin">Entrar al sistema</a>
          </div>
        </div>

        <aside className="hero-card" aria-label="Resumen de plataforma">
          <div className="hero-card-header">
            <Building2 size={24} />
            <span>Panel Terrum</span>
          </div>
          <dl>
            <div>
              <dt>Disponibilidad</dt>
              <dd>Lotes por proyecto y estado</dd>
            </div>
            <div>
              <dt>Ventas</dt>
              <dd>Historial, responsables y avance</dd>
            </div>
            <div>
              <dt>Seguridad</dt>
              <dd>Roles, permisos y 2FA</dd>
            </div>
          </dl>
          <div className="hero-status">
            <CheckCircle2 size={18} /> Backend, catálogo y login funcionando en local
          </div>
        </aside>
      </section>

      <section className="highlight-grid" id="gestion" aria-label="Módulos principales">
        {highlights.map((item) => {
          const Icon = item.icon;

          return (
            <article className="highlight-card" key={item.title}>
              <Icon size={24} />
              <h2>{item.title}</h2>
              <p>{item.description}</p>
            </article>
          );
        })}
      </section>

      <section className="module-section" id="modulos">
        <div className="section-heading">
          <span className="eyebrow">Módulos definidos</span>
          <h2>Una plataforma clara para ventas inmobiliarias campestres</h2>
          <p>
            La idea es que cualquier persona pueda entender qué hacer: consultar proyectos,
            gestionar clientes, reservar lotes, controlar pagos y revisar documentos.
          </p>
        </div>
        <div className="module-grid">
          {modules.map((module) => {
            const Icon = module.icon;

            return (
              <article className="module-card" key={module.title}>
                <Icon size={24} />
                <h3>{module.title}</h3>
                <p>{module.description}</p>
              </article>
            );
          })}
        </div>
      </section>

      <section className="workflow-section">
        <div>
          <span className="eyebrow">Flujo simple</span>
          <h2>De interés a venta, sin perder trazabilidad</h2>
        </div>
        <ol className="workflow-list">
          {steps.map((step) => (
            <li key={step}>{step}</li>
          ))}
        </ol>
      </section>

      <section className="project-preview" id="proyectos">
        <div>
          <span className="eyebrow">Catálogo público</span>
          <h2>Catálogo de proyectos y lotes</h2>
        </div>
        <p>
          Esta sección ya consulta el backend para mostrar proyectos disponibles, lotes,
          precios base y estados comerciales iniciales.
        </p>
      </section>

      <section className="catalog-section" aria-label="Proyectos disponibles">
        {isLoadingProjects && <p className="catalog-message">Cargando proyectos...</p>}

        {!isLoadingProjects && projectError && <p className="catalog-message">{projectError}</p>}

        {!isLoadingProjects && !projectError && projects.length === 0 && (
          <p className="catalog-message">Aún no hay proyectos publicados.</p>
        )}

        {!isLoadingProjects && !projectError && projects.length > 0 && (
          <div className="project-grid">
            {projects.map((project) => (
              <article className="project-card" key={project.id}>
                <div className="project-card-header">
                  <span>{getProjectStatusLabel(project.status)}</span>
                  <strong>{project.availableLots} lotes disponibles</strong>
                </div>
                <h3>{project.name}</h3>
                <p>{project.description}</p>
                <dl className="project-facts">
                  <div>
                    <dt>Ubicación</dt>
                    <dd>{project.location}</dd>
                  </div>
                  <div>
                    <dt>Área</dt>
                    <dd>{project.areaRange}</dd>
                  </div>
                  <div>
                    <dt>Desde</dt>
                    <dd>{formatCurrency(project.startingPrice)}</dd>
                  </div>
                </dl>
                <div className="lot-list">
                  {project.lots.slice(0, 3).map((lot) => (
                    <span className="lot-pill" key={lot.id}>
                      {lot.code} · {getLotStatusLabel(lot.status)}
                    </span>
                  ))}
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      <section className="access-section" id="login">
        <div className="access-copy">
          <span className="eyebrow">Acceso administrativo</span>
          <h2>Inicia sesión para gestionar la operación</h2>
          <p>
            El login ya está conectado al backend con JWT. Por ahora existe un usuario admin
            local para probar el sistema completo.
          </p>
          <ul>
            <li>Correo de prueba: <strong>superadmin@terrum.local</strong></li>
            <li>Contraseña de prueba: <strong>SuperAdmin123*</strong></li>
            <li>Los endpoints administrativos quedan protegidos con token.</li>
          </ul>
        </div>

        <form className="login-card" onSubmit={handleLogin}>
          <div className="login-card-header">
            <LockKeyhole size={24} />
            <div>
              <h3>Iniciar sesión</h3>
              <p>Acceso para administradores y equipo comercial.</p>
            </div>
          </div>
          <label>
            Correo
            <input
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              required
            />
          </label>
          <label>
            Contraseña
            <input
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              required
            />
          </label>
          <button type="submit" disabled={loginStatus === 'loading'}>
            {loginStatus === 'loading' ? 'Ingresando...' : 'Entrar al panel'}
          </button>
          {loginMessage && <p className={`login-message ${loginStatus}`}>{loginMessage}</p>}
        </form>
      </section>

      <section className="register-section" id="registro">
        <div>
          <span className="eyebrow">Registro</span>
          <h2>Registro público para compradores</h2>
          <p>
            Los compradores ya pueden crear su cuenta con correo y contraseña. Los vendedores
            y administradores los crea el superadmin desde el panel interno.
          </p>
        </div>
        <form className="register-panel" onSubmit={handleBuyerRegister}>
          <UserPlus size={28} />
          <strong>Crear cuenta</strong>
          <label>
            Nombre completo
            <input value={buyerName} onChange={(event) => setBuyerName(event.target.value)} required />
          </label>
          <label>
            Correo
            <input value={buyerEmail} onChange={(event) => setBuyerEmail(event.target.value)} type="email" required />
          </label>
          <label>
            Contraseña
            <input value={buyerPassword} onChange={(event) => setBuyerPassword(event.target.value)} type="password" minLength={8} required />
          </label>
          <button type="submit" disabled={registerStatus === 'loading'}>
            {registerStatus === 'loading' ? 'Registrando...' : 'Registrarme como comprador'}
          </button>
          {registerMessage && <span className={`login-message ${registerStatus}`}>{registerMessage}</span>}
        </form>
      </section>
    </main>
  );
}

function formatCurrency(value: number) {
  return new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    maximumFractionDigits: 0,
  }).format(value);
}

function getProjectStatusLabel(status: ProjectSummary['status']) {
  const labels = {
    ACTIVE: 'Activo',
    PLANNED: 'Planeado',
    SOLD_OUT: 'Vendido',
  };

  return labels[status];
}

function getLotStatusLabel(status: ProjectSummary['lots'][number]['status']) {
  const labels = {
    AVAILABLE: 'Disponible',
    RESERVED: 'Reservado',
    SOLD: 'Vendido',
  };

  return labels[status];
}
