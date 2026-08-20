import { useEffect, useState, type FormEvent } from 'react';
import { useParams } from 'react-router-dom';
import { createLot, getAdminLots, getAdminProject, updateLot, updateLotStatus } from '../api/adminProjectsApi';
import { useAuth } from '../../shared/auth/authContext';
import type { AdminLot, LotStatus, PageResponse } from '../../shared/types/domain';
import { formatCurrency, getLotStatusLabel } from '../../shared/utils/formatters';

const initialLotForm = { id: 0, code: '', areaSquareMeters: '', price: '', status: 'AVAILABLE' as LotStatus };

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

  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { if (projectId) { getAdminProject(token, projectId, clearSession).then((p) => setProjectName(p.name)); loadLots(0); } }, [projectId]);

  async function loadLots(page = lotsPage?.page ?? 0) {
    try { setLotsPage(await getAdminLots(token, projectId, { search, status, page, size: 8 }, clearSession)); } catch { setMessage('No se pudieron cargar los lotes.'); }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    try {
      const payload = { code: form.code, areaSquareMeters: Number(form.areaSquareMeters), price: Number(form.price), status: form.status };
      if (form.id) await updateLot(token, form.id, payload, clearSession); else await createLot(token, projectId, payload, clearSession);
      setForm(initialLotForm); setMessage('Lote guardado correctamente.'); await loadLots(0);
    } catch { setMessage('No fue posible guardar el lote. Revisa código duplicado y campos.'); }
  }

  const lots = lotsPage?.content ?? [];
  return (
    <>
      <section className="admin-header"><div><span className="eyebrow">Lotes</span><h1>{projectName || 'Proyecto'}</h1><p>Administra disponibilidad y datos comerciales por lote.</p></div></section>
      {message && <p className="admin-message info">{message}</p>}
      <section className="admin-grid">
        <div className="admin-card"><div className="admin-card-header"><h2>Listado</h2><button type="button" onClick={() => loadLots(0)}>Buscar</button></div><div className="filter-row"><label>Buscar<input value={search} onChange={(e) => setSearch(e.target.value)} /></label><label>Estado<select value={status} onChange={(e) => setStatus(e.target.value as LotStatus | '')}><option value="">Todos</option><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label></div><div className="admin-project-list">{lots.map((lot) => <article className="admin-project-item" key={lot.id}><div><strong>{lot.code}</strong><span>{getLotStatusLabel(lot.status)}</span></div><dl><div><dt>Área</dt><dd>{lot.areaSquareMeters} m²</dd></div><div><dt>Precio</dt><dd>{formatCurrency(lot.price)}</dd></div></dl><div className="button-row"><button type="button" onClick={() => setForm({ id: lot.id, code: lot.code, areaSquareMeters: String(lot.areaSquareMeters), price: String(lot.price), status: lot.status })}>Editar</button><select value={lot.status} onChange={(e) => updateLotStatus(token, lot.id, e.target.value as LotStatus, clearSession).then(() => loadLots())}><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></div></article>)}</div><div className="pagination-row"><button type="button" disabled={!lotsPage || lotsPage.page === 0} onClick={() => loadLots((lotsPage?.page ?? 1) - 1)}>Anterior</button><span>Página {(lotsPage?.page ?? 0) + 1} de {Math.max(lotsPage?.totalPages ?? 1, 1)}</span><button type="button" disabled={!lotsPage || lotsPage.page + 1 >= lotsPage.totalPages} onClick={() => loadLots((lotsPage?.page ?? 0) + 1)}>Siguiente</button></div></div>
        <form className="admin-card project-form" onSubmit={handleSubmit}><div className="admin-card-header"><h2>{form.id ? 'Editar lote' : 'Crear lote'}</h2></div><label>Código<input value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required /></label><label>Área m²<input value={form.areaSquareMeters} onChange={(e) => setForm({ ...form, areaSquareMeters: e.target.value })} type="number" min="1" required /></label><label>Precio<input value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} type="number" min="1" required /></label><label>Estado<select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value as LotStatus })}><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label><button type="submit">Guardar lote</button>{form.id > 0 && <button type="button" onClick={() => setForm(initialLotForm)}>Cancelar edición</button>}</form>
      </section>
    </>
  );
}
