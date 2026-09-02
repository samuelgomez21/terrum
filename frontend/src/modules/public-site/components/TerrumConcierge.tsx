import { useMemo, useState, type FormEvent, type KeyboardEvent } from 'react';
import { ArrowRight, CalendarCheck, RotateCcw, Search } from 'lucide-react';
import { Link } from 'react-router-dom';
import { sendConciergeMessage } from '../api/publicConciergeApi';
import { FavoriteButton, CompareButton, ShareButton } from './PublicActions';
import { SocialContactAction } from './SocialContactAction';
import type { ConciergeIntent, ConciergeQuickReply, ConciergeResult } from '../../shared/types/domain';
import { formatCurrency, getLotStatusLabel } from '../../shared/utils/formatters';

const SESSION_KEY = 'terrum.concierge.session.v1';
const CONTEXT_KEY = 'terrum.concierge.intent.v1';
const examples: ConciergeQuickReply[] = [
  { label: 'Quimbaya', message: 'Busco un lote disponible en Quimbaya' },
  { label: '2.000 m²', message: 'Quiero un lote de unos 2.000 metros' },
  { label: 'Hasta 160 millones', message: 'Máximo 160 millones' },
  { label: 'Plano', message: 'Prefiero un terreno plano' },
];

type ConversationEntry = { role: 'user' | 'assistant'; text: string };

export function TerrumConcierge() {
  const [sessionId, setSessionId] = useState<string | undefined>(() => window.sessionStorage.getItem(SESSION_KEY) ?? undefined);
  const [intent, setIntent] = useState<ConciergeIntent>(() => readStoredIntent());
  const [message, setMessage] = useState('');
  const [conversation, setConversation] = useState<ConversationEntry[]>([
    { role: 'assistant', text: 'Cuéntanos qué estás buscando y revisamos el inventario real publicado por Terrum.' },
  ]);
  const [results, setResults] = useState<ConciergeResult[]>([]);
  const [nextQuestion, setNextQuestion] = useState<string | null>(null);
  const [quickReplies, setQuickReplies] = useState<ConciergeQuickReply[]>(examples);
  const [status, setStatus] = useState<'idle' | 'loading' | 'error'>('idle');
  const [zeroResults, setZeroResults] = useState(false);

  async function askConcierge(text = message) {
    const cleanMessage = text.trim();
    if (!cleanMessage || status === 'loading') return;
    setStatus('loading');
    setConversation((current) => [...current, { role: 'user', text: cleanMessage }]);
    try {
      const response = await sendConciergeMessage({ sessionId, currentIntent: intent, message: cleanMessage, page: 0, size: 6 });
      const assistantText = [response.message, response.nextQuestion].filter(Boolean).join(' ');
      setSessionId(response.sessionId);
      setIntent(response.intent);
      setResults(response.results);
      setNextQuestion(response.nextQuestion ?? null);
      setQuickReplies(response.quickReplies?.length ? response.quickReplies : examples);
      setZeroResults(Boolean(response.zeroResults));
      setConversation((current) => isNewSearchMessage(cleanMessage)
        ? [{ role: 'assistant', text: assistantText }]
        : [...current, { role: 'assistant', text: assistantText }]
      );
      window.sessionStorage.setItem(SESSION_KEY, response.sessionId);
      window.sessionStorage.setItem(CONTEXT_KEY, JSON.stringify(response.intent));
      setMessage('');
      setStatus('idle');
    } catch {
      setConversation((current) => [...current, { role: 'assistant', text: 'No fue posible consultar el Concierge en este momento. Revisa la conexión con el backend.' }]);
      setStatus('error');
    }
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void askConcierge();
  }

  function handleKeyDown(event: KeyboardEvent<HTMLInputElement>) {
    if (event.key === 'Enter') {
      event.preventDefault();
      void askConcierge();
    }
  }

  function resetConversation() {
    setSessionId(undefined);
    setIntent(null);
    setMessage('');
    setResults([]);
    setNextQuestion(null);
    setQuickReplies(examples);
    setZeroResults(false);
    setConversation([{ role: 'assistant', text: 'Listo. Empecemos de nuevo: ¿en qué zona te gustaría invertir?' }]);
    window.sessionStorage.removeItem(SESSION_KEY);
    window.sessionStorage.removeItem(CONTEXT_KEY);
  }

  const resultCountLabel = useMemo(() => `${results.length} resultado${results.length === 1 ? '' : 's'} real${results.length === 1 ? '' : 'es'}`, [results.length]);
  const placeholder = useMemo(() => placeholderFor(nextQuestion), [nextQuestion]);
  const criteriaSummary = useMemo(() => criteriaPartsFromIntent(intent), [intent]);

  return (
    <section className="concierge-section signature-concierge property-finder" aria-labelledby="concierge-title">
      <div className="finder-heading">
        <span className="eyebrow">Terrum Property Finder</span>
        <h2 id="concierge-title">Encuentra el terreno que tienes en mente</h2>
        <p>Describe tu búsqueda con lenguaje natural. Terrum conserva criterios y consulta inventario real, sin propiedades ficticias.</p>
      </div>

      <div className="finder-workspace">
        <div className="finder-status-row">
          <span>{status === 'loading' ? 'Buscando en inventario Terrum' : results.length > 0 ? resultCountLabel : zeroResults ? 'Sin coincidencia exacta' : criteriaSummary.length > 0 ? 'Tu búsqueda se está afinando' : 'Empieza con una idea general'}</span>
          <button type="button" onClick={resetConversation}><RotateCcw size={15} /> Nueva búsqueda</button>
        </div>

        <div className="finder-criteria-panel">
          <span className="finder-kicker">Tu búsqueda</span>
          {criteriaSummary.length > 0 ? <div className="active-filter-row">
            {criteriaSummary.map((value) => <span key={value}>{value}</span>)}
          </div> : <p>Ej. lote plano de unos 2.000 m² en Quimbaya hasta 160 millones.</p>}
        </div>

        {nextQuestion && <div className="finder-question-card">
          <span>Terrum pregunta</span>
          <p>{nextQuestion}</p>
        </div>}

        <form className="concierge-form finder-form" onSubmit={handleSubmit}>
          <label htmlFor="concierge-message">Describe libremente</label>
          <div>
            <input id="concierge-message" value={message} onChange={(event) => setMessage(event.target.value)} onKeyDown={handleKeyDown} maxLength={500} placeholder={placeholder} disabled={status === 'loading'} />
            <button type="submit" disabled={status === 'loading' || !message.trim()}><Search size={18} /> {status === 'loading' ? 'Buscando' : 'Encontrar opciones'}</button>
          </div>
        </form>

        <div className="finder-secondary-row">
          <p className="finder-helper">También podemos buscarlo contigo paso a paso.</p>
          <button type="button" className="step-search-button" disabled={status === 'loading'} onClick={() => void askConcierge('Quiero buscar paso a paso')}>Buscar paso a paso</button>
        </div>

        <div className="concierge-suggestions finder-choices">
          {quickReplies.slice(0, 6).map((reply) => <button key={`${reply.label}-${reply.message}`} type="button" disabled={status === 'loading'} onClick={() => void askConcierge(reply.message)}>{reply.label}</button>)}
        </div>

        {conversation.length > 1 && <details className="finder-history">
          <summary>Ver memoria de conversación</summary>
          <div className="concierge-conversation" aria-live="polite">
            {conversation.slice(-5).map((entry, index) => (
              <div className={`concierge-message ${entry.role}`} key={`${entry.role}-${index}-${entry.text}`}>
                <strong>{entry.role === 'assistant' ? 'Terrum' : 'Tú'}</strong>
                <p>{entry.text}</p>
              </div>
            ))}
          </div>
        </details>}

        {status === 'error' && <p className="form-feedback error">No se pudo consultar el Concierge.</p>}
        {status === 'loading' && <p className="concierge-loading">Buscando en el inventario publicado de Terrum...</p>}
        {zeroResults && <div className="zero-results-panel"><h3>No encontramos una coincidencia exacta.</h3><p>Puedes ajustar algunos criterios. No afirmamos disponibilidad hasta consultar inventario real.</p><div><button type="button" onClick={() => void askConcierge('Cambiar zona')}>Cambiar zona</button><button type="button" onClick={() => void askConcierge('Ajustar presupuesto')}>Ajustar presupuesto</button><button type="button" onClick={() => void askConcierge('Cambiar área')}>Cambiar área</button><button type="button" onClick={() => void askConcierge('Sin preferencia de topografía')}>Sin preferencia de topografía</button></div></div>}
        {results.length > 0 && <div className="concierge-results">{results.map((result) => <ConciergeResultCard key={`${result.projectSlug}-${result.lotId ?? 'project'}`} result={result} />)}</div>}
      </div>
    </section>
  );
}

function placeholderFor(nextQuestion: string | null) {
  if (!nextQuestion) return 'Ej. Busco un lote plano de unos 2.000 m² en Quimbaya';
  if (nextQuestion.includes('zona')) return 'Ej. busco un lote en Quimbaya';
  if (nextQuestion.includes('área')) return 'Ej. unos 2.000 m²';
  if (nextQuestion.includes('presupuesto')) return 'Ej. hasta 160 millones';
  if (nextQuestion.includes('topografía')) return 'Ej. plano, ondulado o me es indiferente';
  return 'Escribe libremente tu respuesta';
}

function isNewSearchMessage(value: string) {
  return value.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').includes('nueva busqueda');
}

function criteriaPartsFromIntent(intent: ConciergeIntent) {
  if (!intent) return [];
  const value = intent as Record<string, unknown>;
  const parts: string[] = [];
  if (typeof value.location === 'string') parts.push(capitalize(value.location));
  const areaMin = toNumber(value.areaMin);
  const areaMax = toNumber(value.areaMax);
  if (areaMin && areaMax) {
    parts.push(`≈ ${Math.round((areaMin + areaMax) / 2).toLocaleString('es-CO')} m²`);
  } else if (areaMin) {
    parts.push(`Desde ${areaMin.toLocaleString('es-CO')} m²`);
  } else if (areaMax) {
    parts.push(`Hasta ${areaMax.toLocaleString('es-CO')} m²`);
  }
  const priceMax = toNumber(value.priceMax);
  if (priceMax) parts.push(`Hasta $${Math.round(priceMax / 1_000_000).toLocaleString('es-CO')} M`);
  if (value.budgetFlexible === true) parts.push('Presupuesto flexible');
  if (typeof value.topography === 'string') parts.push(capitalize(value.topography));
  if (value.topographyFlexible === true) parts.push('Sin preferencia de topografía');
  return parts;
}

function toNumber(value: unknown) {
  return typeof value === 'number' && Number.isFinite(value) ? value : null;
}

function capitalize(value: string) {
  return value.charAt(0).toUpperCase() + value.slice(1);
}

function readStoredIntent(): ConciergeIntent {
  try {
    const savedIntent = window.sessionStorage.getItem(CONTEXT_KEY);
    return savedIntent ? (JSON.parse(savedIntent) as ConciergeIntent) : null;
  } catch {
    window.sessionStorage.removeItem(CONTEXT_KEY);
    return null;
  }
}

function ConciergeResultCard({ result }: { result: ConciergeResult }) {
  const detailUrl = result.lotId ? `/proyectos/${result.projectSlug}/lotes` : `/proyectos/${result.projectSlug}`;
  const visitUrl = result.lotId ? `${detailUrl}#lotes-contacto` : `${detailUrl}#agendar-visita`;
  const whatsappMessage = result.lotCode ? `Hola, estoy interesado en el lote ${result.lotCode} del proyecto ${result.projectName}.` : `Hola, estoy interesado en el proyecto ${result.projectName}.`;
  return (
    <article className="concierge-result-card">
      {result.imageUrl ? <img src={result.imageUrl} alt={`Imagen de ${result.projectName}`} loading="lazy" /> : <div className="result-visual-fallback" aria-hidden="true">Terrum</div>}
      <div>
        <span className={`status-pill ${result.status?.toLowerCase() ?? ''}`}>{result.status ? getLotStatusLabel(result.status) : 'Proyecto'}</span>
        <h3>{result.lotCode ? `Lote ${result.lotCode}` : result.projectName}</h3>
        <p>{result.projectName}{result.location ? ` · ${result.location}` : ''}</p>
        <dl className="lot-card-facts">
          {result.areaSquareMeters && <div><dt>Área</dt><dd>{Number(result.areaSquareMeters).toLocaleString('es-CO')} m²</dd></div>}
          {result.price && <div><dt>Precio</dt><dd>{formatCurrency(result.price)}</dd></div>}
          {result.topography && <div><dt>Topografía</dt><dd>{result.topography}</dd></div>}
          {result.status && <div><dt>Estado</dt><dd>{getLotStatusLabel(result.status)}</dd></div>}
        </dl>
        <div className="lot-actions">
          <Link className="primary-action" to={detailUrl}>Ver propiedad <ArrowRight size={16} /></Link>
          <FavoriteButton item={result.lotId ? { kind: 'lot', projectSlug: result.projectSlug, lotId: result.lotId } : { kind: 'project', slug: result.projectSlug }} compact />
          {result.lotId && <CompareButton item={{ projectSlug: result.projectSlug, lotId: result.lotId }} />}
          <ShareButton title={`${result.lotCode ? `Lote ${result.lotCode}` : result.projectName} | Terrum`} text={result.projectName} />
          <SocialContactAction kind="whatsapp" message={whatsappMessage} />
          <Link className="secondary-action" to={visitUrl}><CalendarCheck size={16} /> Solicitar visita</Link>
        </div>
      </div>
    </article>
  );
}
