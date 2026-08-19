import { useEffect, useState, type FormEvent } from 'react';
import {
  Building2,
  CalendarDays,
  CircleDollarSign,
  FileText,
  LogOut,
  MapPinned,
  Moon,
  Plus,
  Search,
  ShieldCheck,
  Sun,
  UserPlus,
  Users,
  type LucideIcon,
} from 'lucide-react';
import {
  createProject,
  createUser,
  getAdminProjects,
  getUsers,
  login,
  type CreateProjectPayload,
  type LotStatus,
  type PageResponse,
  type ProjectStatus,
  type ProjectSummary,
  type UserRole,
  type UserSummary,
} from '../public-site/projectCatalogApi';

function isValidUserRole(role: string): role is UserRole {
  return ['SUPER_ADMIN', 'ADMIN_TERRUM', 'VENDEDOR', 'COMPRADOR'].includes(role);
}

const projectInitialForm = {
  name: '',
  location: '',
  description: '',
  status: 'ACTIVE' as ProjectStatus,
  startingPrice: '',
  areaRange: '',
  lotCode: '',
  lotArea: '',
  lotPrice: '',
  lotStatus: 'AVAILABLE' as LotStatus,
};

const userInitialForm = {
  fullName: '',
  email: '',
  password: '',
  role: 'VENDEDOR' as UserRole,
  enabled: true,
};

const modules = [
  { key: 'overview', label: 'Resumen', icon: Building2 },
  { key: 'projects', label: 'Proyectos', icon: MapPinned },
  { key: 'users', label: 'Usuarios', icon: Users },
  { key: 'reservations', label: 'Reservas', icon: FileText },
  { key: 'payments', label: 'Pagos', icon: CircleDollarSign },
  { key: 'security', label: 'Seguridad', icon: ShieldCheck },
] as const;

type ModuleKey = (typeof modules)[number]['key'];
type ProjectFormState = typeof projectInitialForm;
type UserFormState = typeof userInitialForm;

export function AdminDashboard() {
  const [token, setToken] = useState(() => localStorage.getItem('terrum_access_token') ?? '');
  const [currentUserRole, setCurrentUserRole] = useState<UserRole | ''>(() => {
    const saved = localStorage.getItem('terrum_user_role') ?? '';
    return isValidUserRole(saved) ? saved : '';
  });
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [activeModule, setActiveModule] = useState<ModuleKey>('overview');
  const [darkMode, setDarkMode] = useState(() => localStorage.getItem('terrum_theme') === 'dark');
  const [projectsPage, setProjectsPage] = useState<PageResponse<ProjectSummary> | null>(null);
  const [usersPage, setUsersPage] = useState<PageResponse<UserSummary> | null>(null);
  const [projectForm, setProjectForm] = useState<ProjectFormState>(projectInitialForm);
  const [userForm, setUserForm] = useState<UserFormState>(userInitialForm);
  const [projectSearch, setProjectSearch] = useState('');
  const [projectStatus, setProjectStatus] = useState<ProjectStatus | ''>('');
  const [projectPageNumber, setProjectPageNumber] = useState(0);
  const [userSearch, setUserSearch] = useState('');
  const [userRole, setUserRole] = useState<UserRole | ''>('');
  const [userEnabled, setUserEnabled] = useState('');
  const [userPageNumber, setUserPageNumber] = useState(0);
  const [isLoading, setIsLoading] = useState(false);
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error' | 'info'>('info');

  useEffect(() => {
    localStorage.setItem('terrum_theme', darkMode ? 'dark' : 'light');
  }, [darkMode]);

  useEffect(() => {
    if (token) {
      getAdminProjects(token, { page: 0, size: 8 })
        .then((data) => {
          setProjectsPage(data);
          setProjectPageNumber(data.page);
        })
        .catch(() => {
          setMessageType('error');
          setMessage('No se pudieron cargar los proyectos administrativos.');
        });

      getUsers(token, { page: 0, size: 8 })
        .then((data) => {
          setUsersPage(data);
          setUserPageNumber(data.page);
        })
        .catch(() => {
          setMessageType('error');
          setMessage('No se pudieron cargar los usuarios.');
        });
    }
  }, [token]);

  async function loadProjects(page = projectPageNumber) {
    if (!token) return;

    try {
      const data = await getAdminProjects(token, {
        search: projectSearch,
        status: projectStatus,
        page,
        size: 8,
      });
      setProjectsPage(data);
      setProjectPageNumber(data.page);
    } catch {
      showMessage('error', 'No se pudieron cargar los proyectos administrativos.');
    }
  }

  async function loadUsers(page = userPageNumber) {
    if (!token) return;

    try {
      const data = await getUsers(token, {
        search: userSearch,
        role: userRole,
        enabled: userEnabled,
        page,
        size: 8,
      });
      setUsersPage(data);
      setUserPageNumber(data.page);
    } catch {
      showMessage('error', 'No se pudieron cargar los usuarios.');
    }
  }

  async function handleLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setIsLoading(true);
    showMessage('info', 'Validando acceso...');

    try {
      const response = await login(email, password);
      localStorage.setItem('terrum_access_token', response.accessToken);
      if (isValidUserRole(response.role)) {
        localStorage.setItem('terrum_user_role', response.role);
        setCurrentUserRole(response.role);
      } else {
        setCurrentUserRole('');
      }
      setToken(response.accessToken);
      showMessage('success', 'Sesión iniciada correctamente.');
    } catch {
      showMessage('error', 'Credenciales inválidas. Si cambiaste de base de datos, reinicia el backend para regenerar el superadmin.');
    } finally {
      setIsLoading(false);
    }
  }

  async function handleCreateProject(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setIsLoading(true);
    showMessage('info', 'Creando proyecto...');

    try {
      await createProject(token, buildProjectPayload(projectForm));
      setProjectForm(projectInitialForm);
      await loadProjects(0);
      showMessage('success', 'Proyecto publicado correctamente.');
    } catch {
      showMessage('error', 'No fue posible crear el proyecto. Revisa los campos.');
    } finally {
      setIsLoading(false);
    }
  }

  async function handleCreateUser(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setIsLoading(true);
    showMessage('info', 'Creando usuario...');

    try {
      await createUser(token, userForm);
      setUserForm(userInitialForm);
      await loadUsers(0);
      showMessage('success', 'Usuario creado correctamente.');
    } catch {
      showMessage('error', 'No fue posible crear el usuario. Revisa si el correo ya existe.');
    } finally {
      setIsLoading(false);
    }
  }

  function handleLogout() {
    localStorage.removeItem('terrum_access_token');
    localStorage.removeItem('terrum_user_role');
    setToken('');
    setCurrentUserRole('');
    setProjectsPage(null);
    setUsersPage(null);
    showMessage('info', 'Sesión cerrada.');
  }

  function showMessage(type: 'success' | 'error' | 'info', text: string) {
    setMessageType(type);
    setMessage(text);
  }

  if (!token) {
    return (
      <main className={`admin-shell admin-login-shell ${darkMode ? 'theme-dark' : ''}`}>
        <button className="theme-toggle login-theme" type="button" onClick={() => setDarkMode((current) => !current)}>
          {darkMode ? <Sun size={18} /> : <Moon size={18} />} {darkMode ? 'Modo claro' : 'Modo oscuro'}
        </button>
        <section className="admin-login-panel">
          <div>
            <span className="eyebrow">Panel Terrum</span>
            <h1>Acceso operativo</h1>
            <p>
              Entra como administrador para crear vendedores, revisar compradores registrados y
              administrar los módulos principales de la plataforma.
            </p>
          </div>
          <form className="admin-login-card" onSubmit={handleLogin}>
            <label>
              Correo
              <input value={email} onChange={(event) => setEmail(event.target.value)} type="email" required />
            </label>
            <label>
              Contraseña
              <input value={password} onChange={(event) => setPassword(event.target.value)} type="password" required />
            </label>
            <button type="submit" disabled={isLoading}>{isLoading ? 'Ingresando...' : 'Iniciar sesión'}</button>
            {message && <p className={`admin-message ${messageType}`}>{message}</p>}
          </form>
        </section>
      </main>
    );
  }

  const projects = projectsPage?.content ?? [];
  const stats = getProjectStats(projects, usersPage?.totalElements ?? 0, projectsPage?.totalElements ?? projects.length);

  return (
    <main className={`admin-shell ${darkMode ? 'theme-dark' : ''}`}>
      <section className="admin-content full-width-admin">
        <header className="admin-topbar">
          <a className="brand" href="/">
            <span className="brand-mark">T</span>
            <span>Terrum</span>
          </a>
          <nav className="admin-module-nav" aria-label="Módulos principales">
            {modules.map((module) => {
              const Icon = module.icon;
              return (
                <button
                  className={activeModule === module.key ? 'active' : ''}
                  key={module.key}
                  type="button"
                  onClick={() => setActiveModule(module.key)}
                >
                  <Icon size={17} /> {module.label}
                </button>
              );
            })}
          </nav>
          <div className="topbar-actions">
            <span className="date-pill"><CalendarDays size={17} /> {formatToday()}</span>
            <button className="theme-toggle" type="button" onClick={() => setDarkMode((current) => !current)}>
              {darkMode ? <Sun size={18} /> : <Moon size={18} />}
            </button>
            <button className="logout-button compact" type="button" onClick={handleLogout}>
              <LogOut size={18} /> Salir
            </button>
          </div>
        </header>

        <section className="admin-header" id="resumen">
          <div>
            <span className="eyebrow">Producto en construcción real</span>
            <h1>{getModuleTitle(activeModule)}</h1>
            <p>{getModuleDescription(activeModule)}</p>
          </div>
          <a className="public-link" href="/">Ver sitio público</a>
        </section>

        {message && <p className={`admin-message ${messageType}`}>{message}</p>}

        {activeModule === 'overview' && <Overview stats={stats} setActiveModule={setActiveModule} />}
        {activeModule === 'projects' && (
          <ProjectsModule
            projectsPage={projectsPage}
            filters={{ projectSearch, projectStatus }}
            form={projectForm}
            isLoading={isLoading}
            setForm={setProjectForm}
            setProjectSearch={setProjectSearch}
            setProjectStatus={setProjectStatus}
            onSearch={() => loadProjects(0)}
            onPage={loadProjects}
            onSubmit={handleCreateProject}
          />
        )}
        {activeModule === 'users' && (
          <UsersModule
            currentUserRole={currentUserRole}
            usersPage={usersPage}
            form={userForm}
            filters={{ userSearch, userRole, userEnabled }}
            isLoading={isLoading}
            setForm={setUserForm}
            setUserSearch={setUserSearch}
            setUserRole={setUserRole}
            setUserEnabled={setUserEnabled}
            onSearch={() => loadUsers(0)}
            onPage={loadUsers}
            onSubmit={handleCreateUser}
          />
        )}
        {['reservations', 'payments', 'security'].includes(activeModule) && <ComingModule module={activeModule} />}
      </section>
    </main>
  );
}

function Overview({ stats, setActiveModule }: { stats: ReturnType<typeof getProjectStats>; setActiveModule: (module: ModuleKey) => void }) {
  return (
    <>
      <section className="admin-stats" aria-label="Indicadores principales">
        <AdminStat icon={Building2} label="Proyectos" value={stats.totalProjects} />
        <AdminStat icon={MapPinned} label="Lotes disponibles" value={stats.availableLots} />
        <AdminStat icon={Users} label="Usuarios" value={stats.totalUsers} />
        <AdminStat icon={CircleDollarSign} label="Valor desde" value={formatCurrency(stats.lowestPrice)} />
      </section>
      <section className="module-launch-grid">
        {modules.filter((module) => module.key !== 'overview').map((module) => {
          const Icon = module.icon;
          return (
            <button key={module.key} type="button" onClick={() => setActiveModule(module.key)}>
              <Icon size={24} />
              <strong>{module.label}</strong>
              <span>{getModuleDescription(module.key)}</span>
            </button>
          );
        })}
      </section>
    </>
  );
}

function ProjectsModule({ projectsPage, filters, form, isLoading, setForm, setProjectSearch, setProjectStatus, onSearch, onPage, onSubmit }: {
  projectsPage: PageResponse<ProjectSummary> | null;
  filters: { projectSearch: string; projectStatus: ProjectStatus | '' };
  form: ProjectFormState;
  isLoading: boolean;
  setForm: React.Dispatch<React.SetStateAction<ProjectFormState>>;
  setProjectSearch: (value: string) => void;
  setProjectStatus: (value: ProjectStatus | '') => void;
  onSearch: () => void;
  onPage: (page: number) => void;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
}) {
  const projects = projectsPage?.content ?? [];

  return (
    <section className="admin-grid">
      <div className="admin-card">
        <div className="admin-card-header">
          <div>
            <span className="eyebrow">Catálogo</span>
            <h2>Proyectos publicados</h2>
          </div>
          <button type="button" onClick={onSearch}><Search size={17} /> Buscar</button>
        </div>
        <div className="filter-row">
          <input value={filters.projectSearch} onChange={(event) => setProjectSearch(event.target.value)} placeholder="Filtrar por nombre o ubicación" />
          <select value={filters.projectStatus} onChange={(event) => setProjectStatus(event.target.value as ProjectStatus | '')}>
            <option value="">Todos los estados</option>
            <option value="ACTIVE">Activos</option>
            <option value="PLANNED">Planeados</option>
            <option value="SOLD_OUT">Vendidos</option>
          </select>
        </div>
        <div className="admin-project-list">
          {projects.map((project) => (
            <article className="admin-project-item" key={project.id}>
              <div>
                <strong>{project.name}</strong>
                <span>{project.location}</span>
              </div>
              <dl>
                <div><dt>Estado</dt><dd>{getProjectStatusLabel(project.status)}</dd></div>
                <div><dt>Lotes</dt><dd>{project.availableLots} disponibles</dd></div>
                <div><dt>Desde</dt><dd>{formatCurrency(project.startingPrice)}</dd></div>
              </dl>
            </article>
          ))}
          {projects.length === 0 && <p className="empty-state">No hay proyectos que coincidan con los filtros.</p>}
        </div>
        <div className="pagination-row">
          <button type="button" disabled={!projectsPage || projectsPage.page === 0} onClick={() => onPage((projectsPage?.page ?? 1) - 1)}>Anterior</button>
          <span>Página {(projectsPage?.page ?? 0) + 1} de {Math.max(projectsPage?.totalPages ?? 1, 1)}</span>
          <button type="button" disabled={!projectsPage || projectsPage.page + 1 >= projectsPage.totalPages} onClick={() => onPage((projectsPage?.page ?? 0) + 1)}>Siguiente</button>
        </div>
      </div>

      <form className="admin-card project-form" onSubmit={onSubmit}>
        <div className="admin-card-header">
          <div><span className="eyebrow">Nuevo registro</span><h2>Crear proyecto</h2></div>
          <Plus size={24} />
        </div>
        <ProjectInputs form={form} setForm={setForm} />
        <button type="submit" disabled={isLoading}>{isLoading ? 'Guardando...' : 'Publicar proyecto'}</button>
      </form>
    </section>
  );
}

function ProjectInputs({ form, setForm }: { form: ProjectFormState; setForm: React.Dispatch<React.SetStateAction<ProjectFormState>> }) {
  function update<Key extends keyof ProjectFormState>(field: Key, value: ProjectFormState[Key]) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  return (
    <>
      <label>Nombre del proyecto<input value={form.name} onChange={(event) => update('name', event.target.value)} required /></label>
      <label>Ubicación<input value={form.location} onChange={(event) => update('location', event.target.value)} required /></label>
      <label>Descripción<textarea value={form.description} onChange={(event) => update('description', event.target.value)} required /></label>
      <div className="form-row">
        <label>Estado<select value={form.status} onChange={(event) => update('status', event.target.value as ProjectStatus)}><option value="ACTIVE">Activo</option><option value="PLANNED">Planeado</option><option value="SOLD_OUT">Vendido</option></select></label>
        <label>Precio desde<input value={form.startingPrice} onChange={(event) => update('startingPrice', event.target.value)} type="number" min="1" required /></label>
      </div>
      <label>Rango de área<input value={form.areaRange} onChange={(event) => update('areaRange', event.target.value)} placeholder="1000 m2 - 1800 m2" required /></label>
      <div className="lot-form-block">
        <strong>Lote inicial</strong>
        <div className="form-row">
          <label>Código<input value={form.lotCode} onChange={(event) => update('lotCode', event.target.value)} required /></label>
          <label>Estado<select value={form.lotStatus} onChange={(event) => update('lotStatus', event.target.value as LotStatus)}><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label>
        </div>
        <div className="form-row">
          <label>Área m2<input value={form.lotArea} onChange={(event) => update('lotArea', event.target.value)} type="number" min="1" required /></label>
          <label>Precio<input value={form.lotPrice} onChange={(event) => update('lotPrice', event.target.value)} type="number" min="1" required /></label>
        </div>
      </div>
    </>
  );
}

function UsersModule(props: {
  currentUserRole: UserRole | '';
  usersPage: PageResponse<UserSummary> | null;
  form: UserFormState;
  filters: { userSearch: string; userRole: UserRole | ''; userEnabled: string };
  isLoading: boolean;
  setForm: React.Dispatch<React.SetStateAction<UserFormState>>;
  setUserSearch: (value: string) => void;
  setUserRole: (value: UserRole | '') => void;
  setUserEnabled: (value: string) => void;
  onSearch: () => void;
  onPage: (page: number) => void;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
}) {
  const { currentUserRole, usersPage, form, filters, isLoading, setForm, setUserSearch, setUserRole, setUserEnabled, onSearch, onPage, onSubmit } = props;

  function update<Key extends keyof UserFormState>(field: Key, value: UserFormState[Key]) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  return (
    <section className="admin-grid">
      <div className="admin-card">
        <div className="admin-card-header">
          <div><span className="eyebrow">Usuarios y roles</span><h2>Personas del sistema</h2></div>
          <button type="button" onClick={onSearch}><Search size={17} /> Buscar</button>
        </div>
        <div className="filter-row">
          <input value={filters.userSearch} onChange={(event) => setUserSearch(event.target.value)} placeholder="Buscar por nombre o correo" />
          <select value={filters.userRole} onChange={(event) => setUserRole(event.target.value as UserRole | '')}>
            <option value="">Todos los roles</option>
            {currentUserRole === 'SUPER_ADMIN' && <option value="SUPER_ADMIN">Superadmin</option>}
            <option value="ADMIN_TERRUM">Admin</option>
            <option value="VENDEDOR">Vendedor</option>
            <option value="COMPRADOR">Comprador</option>
          </select>
          <select value={filters.userEnabled} onChange={(event) => setUserEnabled(event.target.value)}>
            <option value="">Todos</option>
            <option value="true">Activos</option>
            <option value="false">Inactivos</option>
          </select>
        </div>
        <div className="user-table">
          {(usersPage?.content ?? []).map((user) => (
            <article className="user-row" key={user.id}>
              <div><strong>{user.fullName}</strong><span>{user.email}</span></div>
              <span>{getRoleLabel(user.role)}</span>
              <span className={user.enabled ? 'status-ok' : 'status-off'}>{user.enabled ? 'Activo' : 'Inactivo'}</span>
            </article>
          ))}
        </div>
        <div className="pagination-row">
          <button type="button" disabled={!usersPage || usersPage.page === 0} onClick={() => onPage((usersPage?.page ?? 1) - 1)}>Anterior</button>
          <span>Página {(usersPage?.page ?? 0) + 1} de {Math.max(usersPage?.totalPages ?? 1, 1)}</span>
          <button type="button" disabled={!usersPage || usersPage.page + 1 >= usersPage.totalPages} onClick={() => onPage((usersPage?.page ?? 0) + 1)}>Siguiente</button>
        </div>
      </div>
      <form className="admin-card project-form" onSubmit={onSubmit}>
        <div className="admin-card-header"><div><span className="eyebrow">Superadmin</span><h2>Crear usuario</h2></div><UserPlus size={24} /></div>
        <label>Nombre completo<input value={form.fullName} onChange={(event) => update('fullName', event.target.value)} required /></label>
        <label>Correo<input value={form.email} onChange={(event) => update('email', event.target.value)} type="email" required /></label>
        <label>Contraseña temporal<input value={form.password} onChange={(event) => update('password', event.target.value)} type="password" minLength={8} required /></label>
        <label>Rol<select value={form.role} onChange={(event) => update('role', event.target.value as UserRole)}><option value="ADMIN_TERRUM">Admin Terrum</option><option value="VENDEDOR">Vendedor</option><option value="COMPRADOR">Comprador</option>{currentUserRole === 'SUPER_ADMIN' && <option value="SUPER_ADMIN">Superadmin</option>}</select></label>
        <label className="checkbox-field"><input checked={form.enabled} onChange={(event) => update('enabled', event.target.checked)} type="checkbox" /> Usuario activo</label>
        <button type="submit" disabled={isLoading}>{isLoading ? 'Creando...' : 'Crear usuario'}</button>
      </form>
    </section>
  );
}

function ComingModule({ module }: { module: ModuleKey }) {
  return (
    <section className="admin-card roadmap-card">
      <span className="eyebrow">Módulo preparado</span>
      <h2>{getModuleTitle(module)}</h2>
      <p>La navegación, estructura visual y lugar del módulo ya están listos. El siguiente release conecta entidades, endpoints, filtros y permisos específicos.</p>
      <div className="roadmap-grid">
        <span>Filtros y paginación</span><span>CRUD con permisos</span><span>Historial de cambios</span><span>Validaciones</span><span>Reportes</span><span>Auditoría</span>
      </div>
    </section>
  );
}

function AdminStat({ icon: Icon, label, value }: { icon: LucideIcon; label: string; value: string | number }) {
  return <article className="admin-stat"><Icon size={24} /><span>{label}</span><strong>{value}</strong></article>;
}

function buildProjectPayload(form: ProjectFormState): CreateProjectPayload {
  return {
    name: form.name,
    location: form.location,
    description: form.description,
    status: form.status,
    startingPrice: Number(form.startingPrice),
    areaRange: form.areaRange,
    lots: [{ code: form.lotCode, areaSquareMeters: Number(form.lotArea), price: Number(form.lotPrice), status: form.lotStatus }],
  };
}

function getProjectStats(projects: ProjectSummary[], totalUsers: number, totalProjects: number) {
  const availableLots = projects.reduce((total, project) => total + project.availableLots, 0);
  const prices = projects.map((project) => project.startingPrice).filter((price) => price > 0);
  return { totalProjects, availableLots, totalUsers, lowestPrice: prices.length > 0 ? Math.min(...prices) : 0 };
}

function formatCurrency(value: number) {
  return new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 }).format(value);
}

function formatToday() {
  return new Intl.DateTimeFormat('es-CO', { dateStyle: 'medium' }).format(new Date());
}

function getProjectStatusLabel(status: ProjectStatus) {
  return { ACTIVE: 'Activo', PLANNED: 'Planeado', SOLD_OUT: 'Vendido' }[status];
}

function getRoleLabel(role: UserRole) {
  return { SUPER_ADMIN: 'Superadmin', ADMIN_TERRUM: 'Admin', VENDEDOR: 'Vendedor', COMPRADOR: 'Comprador' }[role];
}

function getModuleTitle(module: ModuleKey) {
  return {
    overview: 'Centro de control Terrum',
    projects: 'Gestión de proyectos y lotes',
    users: 'Usuarios, roles y accesos',
    reservations: 'Reservas de lotes',
    payments: 'Pagos y cartera',
    security: 'Seguridad y auditoría',
  }[module];
}

function getModuleDescription(module: ModuleKey) {
  return {
    overview: 'Indicadores principales, accesos rápidos y estado del producto.',
    projects: 'Publica proyectos, controla lotes y alimenta el catálogo público.',
    users: 'El superadmin crea vendedores y administradores; compradores se registran solos.',
    reservations: 'Próximo módulo para separar lotes, controlar estados y responsables.',
    payments: 'Base para comprobantes, saldos, vencimientos y cartera.',
    security: 'Roles, JWT, permisos, sesiones y auditoría de acciones críticas.',
  }[module];
}
