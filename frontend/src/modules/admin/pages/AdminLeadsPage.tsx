import { useEffect, useState } from 'react';
import { getAdminLeads, updateLeadStatus } from '../api/adminLeadsApi';
import { useAuth } from '../../shared/auth/authContext';
import type { AdminLead, LeadStatus, PageResponse } from '../../shared/types/domain';
import { getLeadStatusLabel } from '../../shared/utils/formatters';

export function AdminLeadsPage() {
  const { token, clearSession } = useAuth();
  const [leadsPage, setLeadsPage] = useState<PageResponse<AdminLead> | null>(null);
  const [status, setStatus] = useState<LeadStatus | ''>('');
  const [search, setSearch] = useState('');
  const [projectId, setProjectId] = useState('');

  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { loadLeads(0); }, []);
  async function loadLeads(page = leadsPage?.page ?? 0) { setLeadsPage(await getAdminLeads(token, { status, search, projectId, page, size: 10 }, clearSession)); }
  const leads = leadsPage?.content ?? [];

  return <><section className="admin-header"><div><span className="eyebrow">Leads</span><h1>Interesados</h1><p>Contactos creados desde el sitio público sin registro.</p></div></section><section className="admin-card"><div className="filter-row"><label>Buscar<input value={search} onChange={(e) => setSearch(e.target.value)} /></label><label>Proyecto ID<input value={projectId} onChange={(e) => setProjectId(e.target.value)} type="number" /></label><label>Estado<select value={status} onChange={(e) => setStatus(e.target.value as LeadStatus | '')}><option value="">Todos</option><option value="NEW">Nuevo</option><option value="CONTACTED">Contactado</option><option value="INTERESTED">Interesado</option><option value="DISCARDED">Descartado</option></select></label><button type="button" onClick={() => loadLeads(0)}>Buscar</button></div><div className="admin-project-list">{leads.map((lead) => <article className="admin-project-item" key={lead.id}><div><strong>{lead.fullName}</strong><span>{lead.phone} · {lead.email || 'Sin correo'}</span></div><dl><div><dt>Proyecto</dt><dd>{lead.projectName || '-'}</dd></div><div><dt>Lote</dt><dd>{lead.lotCode || '-'}</dd></div><div><dt>Fecha</dt><dd>{new Date(lead.createdAt).toLocaleDateString('es-CO')}</dd></div></dl><select value={lead.status} onChange={(e) => updateLeadStatus(token, lead.id, e.target.value as LeadStatus, clearSession).then(() => loadLeads())}>{(['NEW', 'CONTACTED', 'INTERESTED', 'DISCARDED'] as LeadStatus[]).map((item) => <option key={item} value={item}>{getLeadStatusLabel(item)}</option>)}</select></article>)}</div><div className="pagination-row"><button type="button" disabled={!leadsPage || leadsPage.page === 0} onClick={() => loadLeads((leadsPage?.page ?? 1) - 1)}>Anterior</button><span>Página {(leadsPage?.page ?? 0) + 1} de {Math.max(leadsPage?.totalPages ?? 1, 1)}</span><button type="button" disabled={!leadsPage || leadsPage.page + 1 >= leadsPage.totalPages} onClick={() => loadLeads((leadsPage?.page ?? 0) + 1)}>Siguiente</button></div></section></>;
}
