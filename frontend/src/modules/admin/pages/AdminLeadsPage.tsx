import { useEffect, useState } from 'react';
import { Search } from 'lucide-react';
import { getAdminLeads, updateLeadStatus } from '../api/adminLeadsApi';
import { useAuth } from '../../shared/auth/authContext';
import type { AdminLead, LeadStatus, PageResponse } from '../../shared/types/domain';
import { getLeadStatusLabel } from '../../shared/utils/formatters';
import { buildWhatsappUrlForNumber } from '../../public-site/config/contactLinks';
import { WhatsAppBrandIcon } from '../../shared/components/SocialIcons';

const leadStatuses: LeadStatus[] = ['NEW', 'CONTACTED', 'INTERESTED', 'DISCARDED'];

export function AdminLeadsPage() {
  const { token, clearSession } = useAuth();
  const [leadsPage, setLeadsPage] = useState<PageResponse<AdminLead> | null>(null);
  const [status, setStatus] = useState<LeadStatus | ''>('');
  const [search, setSearch] = useState('');
  const [projectId, setProjectId] = useState('');
  const [message, setMessage] = useState('');

  useEffect(() => {
    void loadLeads(0);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function loadLeads(page = leadsPage?.page ?? 0) {
    try {
      setLeadsPage(await getAdminLeads(token, { status, search, projectId, page, size: 10 }, clearSession));
      setMessage('');
    } catch {
      setMessage('No fue posible cargar los interesados.');
    }
  }

  const leads = leadsPage?.content ?? [];

  return (
    <>
      <section className="admin-header">
        <div><span className="eyebrow">Leads</span><h1>Interesados comerciales</h1><p>Contactos creados desde el sitio público. Gestiona el estado y responde rápido por WhatsApp.</p></div>
      </section>
      {message && <p className="admin-message error">{message}</p>}
      <section className="admin-card">
        <div className="admin-card-header"><div><span className="eyebrow">Bandeja comercial</span><h2>Leads recibidos</h2></div><button type="button" onClick={() => void loadLeads(0)}><Search size={17} /> Buscar</button></div>
        <div className="filter-row">
          <label>Buscar<input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Nombre, teléfono o correo" /></label>
          <label>Proyecto ID<input value={projectId} onChange={(event) => setProjectId(event.target.value)} type="number" min="1" /></label>
          <label>Estado<select value={status} onChange={(event) => setStatus(event.target.value as LeadStatus | '')}><option value="">Todos</option>{leadStatuses.map((item) => <option key={item} value={item}>{getLeadStatusLabel(item)}</option>)}</select></label>
        </div>
        <div className="admin-project-list lead-list">
          {leads.map((lead) => (
            <article className="admin-project-item lead-item" key={lead.id}>
              <div>
                <strong>{lead.fullName}</strong>
                <span>{lead.phone} · {lead.email || 'Sin correo'}</span>
                {lead.message && <p className="lead-message">“{lead.message}”</p>}
              </div>
              <dl>
                <div><dt>Proyecto</dt><dd>{lead.projectName || '—'}</dd></div>
                <div><dt>Lote</dt><dd>{lead.lotCode || '—'}</dd></div>
                <div><dt>Fecha</dt><dd>{new Date(lead.createdAt).toLocaleDateString('es-CO')}</dd></div>
              </dl>
              <div className="button-row lead-actions">
                <select value={lead.status} aria-label={`Estado de ${lead.fullName}`} onChange={(event) => void updateLeadStatus(token, lead.id, event.target.value as LeadStatus, clearSession).then(() => loadLeads())}>{leadStatuses.map((item) => <option key={item} value={item}>{getLeadStatusLabel(item)}</option>)}</select>
                {lead.phone && <a className="whatsapp-admin-action" href={buildWhatsappUrlForNumber(lead.phone, `Hola ${lead.fullName}, te escribimos de Terrum sobre ${lead.projectName ? `el proyecto ${lead.projectName}` : 'tu solicitud'}.`)} target="_blank" rel="noreferrer"><WhatsAppBrandIcon size={16} /> WhatsApp</a>}
              </div>
            </article>
          ))}
          {leads.length === 0 && <p className="empty-state">No hay leads con estos filtros.</p>}
        </div>
        <div className="pagination-row"><button type="button" disabled={!leadsPage || leadsPage.page === 0} onClick={() => void loadLeads((leadsPage?.page ?? 1) - 1)}>Anterior</button><span>Página {(leadsPage?.page ?? 0) + 1} de {Math.max(leadsPage?.totalPages ?? 1, 1)}</span><button type="button" disabled={!leadsPage || leadsPage.page + 1 >= leadsPage.totalPages} onClick={() => void loadLeads((leadsPage?.page ?? 0) + 1)}>Siguiente</button></div>
      </section>
    </>
  );
}
