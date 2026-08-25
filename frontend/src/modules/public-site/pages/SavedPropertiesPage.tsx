import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getPublicProjectLots, getPublicProjects } from '../api/publicProjectsApi';
import { getCompareItems, getFavorites, getRecents, type CompareItem, type FavoriteItem, type RecentItem } from '../utils/publicPreferences';
import { FeedbackState } from '../../shared/components/FeedbackState';
import type { LotSummary, PublicProjectCard } from '../../shared/types/domain';
import { formatCurrency, getLotStatusLabel } from '../../shared/utils/formatters';
import { setPageMetadata } from '../../shared/utils/seo';

type ResolvedLot = { projectSlug: string; projectName: string; lot: LotSummary };

export function SavedPropertiesPage() {
  const [projects, setProjects] = useState<PublicProjectCard[]>([]);
  const [lots, setLots] = useState<ResolvedLot[]>([]);
  const [compare, setCompare] = useState<ResolvedLot[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState(false);

  const resolveLots = useCallback(async (items: Array<FavoriteItem | CompareItem | RecentItem>) => {
    const lotItems = items.filter((item): item is Extract<FavoriteItem | RecentItem, { kind: 'lot' }> | CompareItem => 'lotId' in item && 'projectSlug' in item);
    const byProject = [...new Set(lotItems.map((item) => item.projectSlug))];
    const responses = await Promise.all(byProject.map((slug) => getPublicProjectLots(slug, { page: 0, size: 100 }).catch(() => null)));
    return responses.flatMap((response) => response ? lotItems.filter((item) => item.projectSlug === response.projectSlug).map((item) => {
      const lot = response.lots.content.find((entry) => entry.id === item.lotId);
      return lot ? { projectSlug: response.projectSlug, projectName: response.projectName, lot } : null;
    }).filter(Boolean) as ResolvedLot[] : []);
  }, []);

  const loadPreferences = useCallback(async () => {
    setIsLoading(true);
    try {
      const favorites = getFavorites();
      const recents = getRecents();
      const compareItems = getCompareItems();
      const projectsPage = await getPublicProjects({ page: 0, size: 100 });
      const projectSlugs = new Set([...favorites, ...recents].filter((item): item is Extract<FavoriteItem | RecentItem, { kind: 'project' }> => item.kind === 'project').map((item) => item.slug));
      setProjects(projectsPage.content.filter((project) => projectSlugs.has(project.slug)));
      setLots(await resolveLots([...favorites, ...recents]));
      setCompare(await resolveLots(compareItems));
      setError(false);
    } catch {
      setError(true);
    } finally {
      setIsLoading(false);
    }
  }, [resolveLots]);

  useEffect(() => {
    setPageMetadata('Mi cuenta | Terrum', 'Favoritos, comparador y vistos recientemente guardados localmente en este navegador.');
    const timerId = window.setTimeout(() => {
      void loadPreferences();
    }, 0);
    return () => window.clearTimeout(timerId);
  }, [loadPreferences]);

  if (isLoading) return <FeedbackState title="Cargando tus selecciones" description="Validando contra el inventario real actual." />;
  if (error) return <FeedbackState tone="error" title="No se pudieron cargar tus selecciones" description="Intenta de nuevo cuando el backend esté disponible." />;

  const isEmpty = projects.length === 0 && lots.length === 0 && compare.length === 0;
  return (
    <section className="saved-page">
      <div className="page-heading">
        <span className="eyebrow">Preferencias locales</span>
        <h1>Favoritos, vistos y comparador</h1>
        <p>Esta información vive en tu navegador. Los precios, áreas y disponibilidad se vuelven a consultar al backend antes de mostrarse.</p>
      </div>
      {isEmpty && <FeedbackState title="Aún no tienes selecciones" description="Guarda o compara proyectos y lotes reales desde el catálogo o el Concierge." />}
      {projects.length > 0 && <section className="content-card"><h2>Proyectos guardados o vistos</h2><div className="saved-list">{projects.map((project) => <Link key={project.id} to={`/proyectos/${project.slug}`}><strong>{project.name}</strong><span>{project.location}</span></Link>)}</div></section>}
      {lots.length > 0 && <section className="content-card"><h2>Lotes guardados o vistos</h2><LotList lots={lots} /></section>}
      {compare.length > 0 && <section className="content-card compare-section"><h2>Comparador</h2><LotList lots={compare} compare /></section>}
    </section>
  );
}

function LotList({ lots, compare = false }: { lots: ResolvedLot[]; compare?: boolean }) {
  return <div className={compare ? 'compare-grid' : 'saved-lot-grid'}>{lots.map(({ projectSlug, projectName, lot }) => <article key={`${projectSlug}-${lot.id}`} className="saved-lot-card"><span className={`status-pill ${lot.status.toLowerCase()}`}>{getLotStatusLabel(lot.status)}</span><h3>Lote {lot.code}</h3><p>{projectName}</p><dl className="lot-card-facts"><div><dt>Área</dt><dd>{Number(lot.areaSquareMeters).toLocaleString('es-CO')} m²</dd></div><div><dt>Precio</dt><dd>{formatCurrency(lot.price)}</dd></div>{lot.topography && <div><dt>Topografía</dt><dd>{lot.topography}</dd></div>}</dl><Link className="text-link" to={`/proyectos/${projectSlug}/lotes`}>Ver lote actual</Link></article>)}</div>;
}
