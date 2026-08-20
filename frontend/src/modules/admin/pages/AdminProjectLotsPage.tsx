import { useEffect, useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Search } from 'lucide-react';
import { createLot, deleteLot, getAdminLots, getAdminProject, updateLot, updateLotStatus } from '../api/adminProjectsApi';
import { useAuth } from '../../shared/auth/authContext';
import type { AdminLot, LotStatus, PageResponse } from '../../shared/types/domain';
import { formatCurrency, getLotStatusLabel } from '../../shared/utils/formatters';

const topographyOptions = ['Plana', 'Ondulada', 'Inclinada', 'Mixta'];
const initialLotForm = { id: 0, code: '', areaSquareMeters: '', price: '', status: 'AVAILABLE' as LotStatus, topography: 'Plana', commercialNote: '' };

export function AdminProjectLotsPage() {
  const { id } = useParams<{ id: string }>();
  const projectId = Number(id);
  const { token, clearSession } = useAuth();
  const [projectName, setProjectName] = useState('');
  const [lotsPage, setLotsPage] = useState<PageResponse<AdminLot> | null>(null);
  const [form, setForm] = useState(initialLotForm);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<LotStatus | ''>('');
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error' | 'info'>('info');

  useEffect(() => {
    if (!projectId) return;
    void getAdminProject(token, projectId, clearSession).then((project) => setProjectName(project.name));
    void loadLots(0);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [projectId]);

  async function loadLots(page = lotsPage?.page ?? 0) {
    try {
      setLotsPage(await getAdminLots(token, projectId, { search, status, page, size: 8 }, clearSession));
      setMessage('');
    } catch {
      showMessage('error', 'No se pudieron cargar los lotes.');
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    try {
      const payload = { code: form.code.trim(), areaSquareMeters: Number(form.areaSquareMeters), price: Number(form.price), status: form.status, topography: form.topography || undefined, commercialNote: form.commercialNote.trim() || undefined };
      if (form.id) await updateLot(token, form.id, payload, clearSession);
      else await createLot(token, projectId, payload, clearSession);
      setForm(initialLotForm);
      showMessage('success', 'Lote guardado correctamente.');
      await loadLots(0);
    } catch {
      showMessage('error', 'No fue posible guardar el lote. Revisa código duplicado y campos obligatorios.');
    }
  }

  async function handleDelete(lotId: number) {
    try {
      await deleteLot(token, lotId, clearSession);
      showMessage('success', 'Lote eliminado correctamente.');
      await loadLots(0);
    } catch {
      showMessage('error', 'No fue posible eliminar el lote. Puede tener leads asociados.');
    }
  }

  function showMessage(type: 'success' | 'error' | 'info', text: string) {
    setMessageType(type);
    setMessage(text);
  }

  const lots = lotsPage?.content ?? [];

  return (
    <>
      <section className="admin-header admin-header-split">
        <div><span className="eyebrow">Lotes</span><h1>{projectName || 'Proyecto'}</h1><p>Administra códigos, área, precio, estado, topografía y observación comercial.</p></div>
        <Link className="secondary-action" to={`/admin/proyectos/${projectId}`}><ArrowLeft size={16} /> Volver al proyecto</Link>
      </section>
      {message && <p className={`admin-message ${messageType}`}>{message}</p>}
      <section className="admin-grid lots-admin-grid">
        <div className="admin-card">
          <div className="admin-card-header"><div><span className="eyebrow">Inventario</span><h2>Lotes del proyecto</h2></div><button type="button" onClick={() => void loadLots(0)}><Search size={17} /> Buscar</button></div>
          <div className="filter-row">
            <label>Buscar<input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Código o texto" /></label>
            <label>Estado<select value={status} onChange={(event) => setStatus(event.target.value as LotStatus | '')}><option value="">Todos</option><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label>
          </div>
          <div className="admin-project-list">
            {lots.map((lot) => (
              <article className="admin-project-item lot-list-item" key={lot.id}>
                <div><strong>Lote {lot.code}</strong><span>{getLotStatusLabel(lot.status)} · {lot.topography || 'Topografía pendiente'}</span></div>
                <dl>
                  <div><dt>Área</dt><dd>{lot.areaSquareMeters.toLocaleString('es-CO')} m²</dd></div>
                  <div><dt>Precio</dt><dd>{formatCurrency(lot.price)}</dd></div>
                  <div><dt>Observación</dt><dd>{lot.commercialNote || '—'}</dd></div>
                </dl>
                <div className="button-row">
                  <button type="button" onClick={() => setForm({ id: lot.id, code: lot.code, areaSquareMeters: String(lot.areaSquareMeters), price: String(lot.price), status: lot.status, topography: lot.topography ?? 'Plana', commercialNote: lot.commercialNote ?? '' })}>Editar</button>
                  <button className="danger-action" type="button" onClick={() => void handleDelete(lot.id)}>Eliminar</button>
                  <label className="inline-select">Estado<select value={lot.status} onChange={(event) => void updateLotStatus(token, lot.id, event.target.value as LotStatus, clearSession).then(() => loadLots())}><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label>
                </div>
              </article>
            ))}
            {lots.length === 0 && <p className="empty-state">No hay lotes que coincidan con los filtros.</p>}
          </div>
          <div className="pagination-row"><button type="button" disabled={!lotsPage || lotsPage.page === 0} onClick={() => void loadLots((lotsPage?.page ?? 1) - 1)}>Anterior</button><span>Página {(lotsPage?.page ?? 0) + 1} de {Math.max(lotsPage?.totalPages ?? 1, 1)}</span><button type="button" disabled={!lotsPage || lotsPage.page + 1 >= lotsPage.totalPages} onClick={() => void loadLots((lotsPage?.page ?? 0) + 1)}>Siguiente</button></div>
        </div>

        <form className="admin-card project-form" onSubmit={handleSubmit}>
          <div className="admin-card-header"><div><span className="eyebrow">{form.id ? 'Edición' : 'Nuevo lote'}</span><h2>{form.id ? `Editar ${form.code}` : 'Agregar lote'}</h2></div></div>
          <label>Código<input value={form.code} onChange={(event) => setForm({ ...form, code: event.target.value })} required /></label>
          <label>Área m²<input value={form.areaSquareMeters} onChange={(event) => setForm({ ...form, areaSquareMeters: event.target.value })} type="number" min="1" required /></label>
          <label>Precio<input value={form.price} onChange={(event) => setForm({ ...form, price: event.target.value })} type="number" min="1" required /></label>
          <label>Estado<select value={form.status} onChange={(event) => setForm({ ...form, status: event.target.value as LotStatus })}><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label>
          <label>Topografía<select value={form.topography} onChange={(event) => setForm({ ...form, topography: event.target.value })}>{topographyOptions.map((option) => <option key={option} value={option}>{option}</option>)}</select></label>
          <label>Observación comercial<textarea value={form.commercialNote} onChange={(event) => setForm({ ...form, commercialNote: event.target.value })} maxLength={240} /></label>
          <button type="submit">Guardar lote</button>
          {form.id > 0 && <button className="secondary-action" type="button" onClick={() => setForm(initialLotForm)}>Cancelar edición</button>}
        </form>
      </section>
    </>
  );
}
