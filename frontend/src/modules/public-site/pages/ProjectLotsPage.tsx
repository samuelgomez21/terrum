import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Search } from 'lucide-react';
import { getPublicProjectLots } from '../api/publicProjectsApi';
import { InterestForm } from '../components/InterestForm';
import { CompareButton, FavoriteButton, ShareButton } from '../components/PublicActions';
import { SocialContactAction } from '../components/SocialContactAction';
import { rememberLot } from '../utils/publicPreferences';
import { FeedbackState } from '../../shared/components/FeedbackState';
import type { LotStatus, PublicProjectLots } from '../../shared/types/domain';
import { formatCurrency, getLotStatusLabel } from '../../shared/utils/formatters';
import { setPageMetadata } from '../../shared/utils/seo';

const initialFilters = { search: '', status: '' as LotStatus | '', areaMin: '', areaMax: '', priceMin: '', priceMax: '' };

export function ProjectLotsPage() {
  const { slug } = useParams<{ slug: string }>();
  const [data, setData] = useState<PublicProjectLots | null>(null);
  const [filters, setFilters] = useState(initialFilters);
  const [page, setPage] = useState(0);
  const [selectedLotId, setSelectedLotId] = useState<number | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState(false);

  useEffect(() => {
    if (!slug) return;
    getPublicProjectLots(slug, { ...filters, page, size: 9 })
      .then((response) => {
        setData(response);
        setPageMetadata(`Lotes | Terrum`, `Lotes del proyecto ${response.projectName} con disponibilidad real.`);
        setError(false);
      })
      .catch(() => setError(true))
      .finally(() => setIsLoading(false));
  }, [filters, page, slug]);

  if (isLoading && !data) return <FeedbackState title="Cargando lotes" description="Consultando disponibilidad del proyecto." />;
  if (error || !data) return <FeedbackState tone="error" title="No se pudieron cargar los lotes" description="Intenta de nuevo o vuelve al detalle del proyecto." />;

  const selectedLot = data.lots.content.find((lot) => lot.id === selectedLotId) ?? null;

  return (
    <section className="project-lots-page">
      <Link className="text-link back-link" to={`/proyectos/${data.projectSlug}`}><ArrowLeft size={17} /> Volver al proyecto</Link>
      <div className="page-heading lots-heading">
        <span className="eyebrow">Lotes disponibles</span>
        <h1>{data.projectName}</h1>
        <p>Consulta disponibilidad, precio, área y déjanos tus datos si algún lote te interesa.</p>
      </div>
      <div className="availability-summary">
        <article><span>Disponibles</span><strong>{data.availableLots}</strong></article>
        <article><span>Reservados</span><strong>{data.reservedLots}</strong></article>
        <article><span>Vendidos</span><strong>{data.soldLots}</strong></article>
      </div>
      <div className="lot-filters">
        <label>Buscar código<input value={filters.search} onChange={(event) => { setPage(0); setFilters({ ...filters, search: event.target.value }); }} /></label>
        <label>Estado<select value={filters.status} onChange={(event) => { setPage(0); setFilters({ ...filters, status: event.target.value as LotStatus | '' }); }}><option value="">Todos</option><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label>
        <label>Área min<input type="number" min="0" value={filters.areaMin} onChange={(event) => { setPage(0); setFilters({ ...filters, areaMin: event.target.value }); }} /></label>
        <label>Área max<input type="number" min="0" value={filters.areaMax} onChange={(event) => { setPage(0); setFilters({ ...filters, areaMax: event.target.value }); }} /></label>
        <label>Precio min<input type="number" min="0" value={filters.priceMin} onChange={(event) => { setPage(0); setFilters({ ...filters, priceMin: event.target.value }); }} /></label>
        <label>Precio max<input type="number" min="0" value={filters.priceMax} onChange={(event) => { setPage(0); setFilters({ ...filters, priceMax: event.target.value }); }} /></label>
        <button type="button" onClick={() => { setPage(0); setFilters(initialFilters); }}><Search size={16} /> Limpiar</button>
      </div>
      <div className="lots-layout">
        <div>
          <div className="lot-card-grid">
            {data.lots.content.map((lot) => (
              <article className="lot-card" key={lot.id}>
                <div className="lot-card-header">
                  <span className={`status-pill ${lot.status.toLowerCase()}`}>{getLotStatusLabel(lot.status)}</span>
                  <h2>Lote {lot.code}</h2>
                </div>
                <dl className="lot-card-facts lot-primary-facts">
                  <div><dt>Código</dt><dd>{lot.code}</dd></div>
                  <div><dt>Área</dt><dd>{Number(lot.areaSquareMeters).toLocaleString('es-CO')} m²</dd></div>
                  <div><dt>Precio</dt><dd>{formatCurrency(lot.price)}</dd></div>
                </dl>
                <dl className="lot-secondary-facts">
                  <div><dt>Topografía</dt><dd>{lot.topography || 'Por confirmar'}</dd></div>
                  <div><dt>Disponibilidad</dt><dd>{getLotStatusLabel(lot.status)}</dd></div>
                </dl>
                {lot.commercialNote && <p className="lot-commercial-note">{lot.commercialNote}</p>}
                <div className="lot-actions">
                  <button className="primary-action" type="button" onClick={() => { setSelectedLotId(lot.id); rememberLot(data.projectSlug, lot); }}>Me interesa este lote</button>
                  <FavoriteButton item={{ kind: 'lot', projectSlug: data.projectSlug, lotId: lot.id }} />
                  <CompareButton item={{ projectSlug: data.projectSlug, lotId: lot.id }} />
                  <ShareButton title={`Lote ${lot.code} | ${data.projectName}`} text={`Lote ${lot.code} en ${data.projectName}`} />
                  <SocialContactAction kind="whatsapp" message={`Hola, estoy interesado en el lote ${lot.code} del proyecto ${data.projectName}.`} />
                </div>
              </article>
            ))}
            {data.lots.content.length === 0 && <FeedbackState title="No hay lotes con esos filtros" description="Ajusta área, precio o disponibilidad para consultar nuevamente el inventario real." />}
          </div>
          <div className="pagination-row public-pagination">
            <button type="button" disabled={data.lots.page === 0} onClick={() => setPage(data.lots.page - 1)}>Anterior</button>
            <span>Página {data.lots.page + 1} de {Math.max(data.lots.totalPages, 1)}</span>
            <button type="button" disabled={data.lots.page + 1 >= data.lots.totalPages} onClick={() => setPage(data.lots.page + 1)}>Siguiente</button>
          </div>
        </div>
        <div id="lotes-contacto">
          <InterestForm projectId={data.projectId} projectName={data.projectName} lotId={selectedLot?.id} lotCode={selectedLot?.code} defaultMessage={selectedLot ? `Me interesa el lote ${selectedLot.code}.` : `Quiero información sobre ${data.projectName}.`} compact />
        </div>
      </div>
      <nav className="mobile-sticky-cta" aria-label="Acciones rápidas de lotes">
        <a href="#lotes-contacto">Me interesa</a>
        <SocialContactAction kind="whatsapp" message={selectedLot ? `Hola, estoy interesado en el lote ${selectedLot.code} del proyecto ${data.projectName}.` : `Hola, estoy interesado en los lotes del proyecto ${data.projectName}.`} className="mobile-sticky-link">WhatsApp</SocialContactAction>
      </nav>
    </section>
  );
}
