import { useEffect, useState, type FormEvent } from 'react';
import { Search, UserPlus } from 'lucide-react';
import { createUser, getUsers, resendInvitation, updateUser } from '../api/adminUsersApi';
import { useAuth } from '../../shared/auth/authContext';
import type { PageResponse, UserRole, UserSummary } from '../../shared/types/domain';
import { getRoleLabel } from '../../shared/utils/formatters';

const userInitialForm = {
  fullName: '',
  email: '',
  role: 'VENDEDOR' as UserRole,
  enabled: false,
};

type UserFormState = typeof userInitialForm;

export function AdminUsersPage() {
  const { token, role: currentUserRole, clearSession } = useAuth();
  const [usersPage, setUsersPage] = useState<PageResponse<UserSummary> | null>(null);
  const [userForm, setUserForm] = useState<UserFormState>(userInitialForm);
  const [userSearch, setUserSearch] = useState('');
  const [userRole, setUserRole] = useState<UserRole | ''>('');
  const [userEnabled, setUserEnabled] = useState('');
  const [userPageNumber, setUserPageNumber] = useState(0);
  const [isLoading, setIsLoading] = useState(false);
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error' | 'info'>('info');

  useEffect(() => {
    let isMounted = true;

    getUsers(token, { page: 0, size: 8 }, clearSession)
      .then((data) => {
        if (!isMounted) return;
        setUsersPage(data);
        setUserPageNumber(data.page);
      })
      .catch(() => {
        if (!isMounted) return;
        setMessageType('error');
        setMessage('No se pudieron cargar los usuarios.');
      });

    return () => {
      isMounted = false;
    };
  }, [clearSession, token]);

  async function loadUsers(page = userPageNumber) {
    try {
      const data = await getUsers(token, { search: userSearch, role: userRole, enabled: userEnabled, page, size: 8 }, clearSession);
      setUsersPage(data);
      setUserPageNumber(data.page);
    } catch {
      showMessage('error', 'No se pudieron cargar los usuarios.');
    }
  }

  async function handleCreateUser(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setIsLoading(true);
    showMessage('info', 'Creando invitación...');

    try {
      await createUser(token, userForm, clearSession);
      setUserForm(userInitialForm);
      await loadUsers(0);
      showMessage('success', 'Usuario invitado. El correo fue enviado.');
    } catch {
      showMessage('error', 'No fue posible invitar el usuario. Revisa permisos o correo duplicado.');
    } finally {
      setIsLoading(false);
    }
  }

  function showMessage(type: 'success' | 'error' | 'info', text: string) {
    setMessageType(type);
    setMessage(text);
  }

  function update<Key extends keyof UserFormState>(field: Key, value: UserFormState[Key]) {
    setUserForm((current) => ({ ...current, [field]: value }));
  }

  async function toggleUser(user: UserSummary) {
    try {
      await updateUser(token, user.id, { enabled: !user.enabled }, clearSession);
      await loadUsers();
      showMessage('success', user.enabled ? 'Usuario desactivado.' : 'Usuario activado.');
    } catch {
      showMessage('error', 'No fue posible actualizar el usuario.');
    }
  }

  async function handleResendInvitation(user: UserSummary) {
    try {
      await resendInvitation(token, user.id, clearSession);
      await loadUsers();
      showMessage('success', 'Invitación reenviada.');
    } catch {
      showMessage('error', 'No fue posible reenviar la invitación.');
    }
  }

  return (
    <>
      <section className="admin-header">
        <div><span className="eyebrow">Usuarios</span><h1>Usuarios, roles y accesos</h1><p>Invita y administra usuarios internos. No hay registro público de compradores.</p></div>
      </section>
      {message && <p className={`admin-message ${messageType}`}>{message}</p>}
      <section className="admin-grid">
        <div className="admin-card">
          <div className="admin-card-header">
            <div><span className="eyebrow">Directorio</span><h2>Personas del sistema</h2></div>
            <button type="button" onClick={() => loadUsers(0)}><Search size={17} /> Buscar</button>
          </div>
          <div className="filter-row">
            <label><span>Buscar</span><input value={userSearch} onChange={(event) => setUserSearch(event.target.value)} placeholder="Nombre o correo" /></label>
            <label><span>Rol</span><select value={userRole} onChange={(event) => setUserRole(event.target.value as UserRole | '')}><option value="">Todos</option>{currentUserRole === 'SUPER_ADMIN' && <option value="SUPER_ADMIN">Superadmin</option>}<option value="ADMIN_TERRUM">Admin</option><option value="VENDEDOR">Vendedor</option><option value="COMPRADOR">Comprador</option></select></label>
            <label><span>Estado</span><select value={userEnabled} onChange={(event) => setUserEnabled(event.target.value)}><option value="">Todos</option><option value="true">Activos</option><option value="false">Inactivos</option></select></label>
          </div>
          <div className="user-table">
            {(usersPage?.content ?? []).map((user) => (
              <article className="user-row" key={user.id}>
                <div><strong>{user.fullName}</strong><span>{user.email}</span></div>
                <span>{getRoleLabel(user.role)}</span>
                <span>{user.invitationStatus ?? (user.enabled ? 'ACTIVE' : 'NONE')}</span>
                <span className={user.enabled ? 'status-ok' : 'status-off'}>{user.enabled ? 'Activo' : 'Inactivo'}</span>
                {currentUserRole === 'SUPER_ADMIN' && <button type="button" onClick={() => toggleUser(user)}>{user.enabled ? 'Desactivar' : 'Activar'}</button>}
                {currentUserRole === 'SUPER_ADMIN' && user.invitationStatus !== 'ACCEPTED' && <button type="button" onClick={() => handleResendInvitation(user)}>Reenviar</button>}
              </article>
            ))}
            {(usersPage?.content ?? []).length === 0 && <p className="empty-state">No hay usuarios que coincidan con los filtros.</p>}
          </div>
          <div className="pagination-row">
            <button type="button" disabled={!usersPage || usersPage.page === 0} onClick={() => loadUsers((usersPage?.page ?? 1) - 1)}>Anterior</button>
            <span>Página {(usersPage?.page ?? 0) + 1} de {Math.max(usersPage?.totalPages ?? 1, 1)}</span>
            <button type="button" disabled={!usersPage || usersPage.page + 1 >= usersPage.totalPages} onClick={() => loadUsers((usersPage?.page ?? 0) + 1)}>Siguiente</button>
          </div>
        </div>

        <form className="admin-card project-form" onSubmit={handleCreateUser}>
          <div className="admin-card-header"><div><span className="eyebrow">Nuevo acceso</span><h2>Invitar usuario</h2></div><UserPlus size={24} /></div>
          <label>Nombre completo<input value={userForm.fullName} onChange={(event) => update('fullName', event.target.value)} required /></label>
          <label>Correo<input value={userForm.email} onChange={(event) => update('email', event.target.value)} type="email" required /></label>
          <label>Rol<select value={userForm.role} onChange={(event) => update('role', event.target.value as UserRole)}><option value="ADMIN_TERRUM">Admin Terrum</option><option value="VENDEDOR">Vendedor</option>{currentUserRole === 'SUPER_ADMIN' && <option value="SUPER_ADMIN">Superadmin</option>}</select></label>
          <p className="form-helper">El usuario recibirá un enlace seguro para definir su contraseña y activar la cuenta.</p>
          <button type="submit" disabled={isLoading || currentUserRole !== 'SUPER_ADMIN'}>{isLoading ? 'Enviando...' : 'Enviar invitación'}</button>
        </form>
      </section>
    </>
  );
}
