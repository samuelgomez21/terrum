import { useState } from 'react';
import { Heart, Scale, Share2 } from 'lucide-react';
import { isCompared, isFavorite, toggleCompare, toggleFavorite, type CompareItem, type FavoriteItem } from '../utils/publicPreferences';

export function FavoriteButton({ item, compact = false }: { item: FavoriteItem; compact?: boolean }) {
  const [active, setActive] = useState(() => isFavorite(item));
  const [feedback, setFeedback] = useState('');

  function handleClick() {
    const nextFavorites = toggleFavorite(item);
    const nextActive = nextFavorites.some((favorite) => JSON.stringify(favorite) === JSON.stringify(item));
    setActive(nextActive);
    if (nextActive) {
      setFeedback('Guardado');
      window.setTimeout(() => setFeedback(''), 1800);
    }
  }

  return (
    <span className="preference-wrap">
      <button className={`preference-action ${active ? 'active saved-pulse' : ''}`} type="button" onClick={handleClick} aria-pressed={active} aria-label={active ? 'Quitar de guardados' : 'Guardar propiedad'}>
        <Heart size={16} aria-hidden="true" /> {compact ? (active ? 'Guardado' : 'Guardar') : (active ? 'Guardado' : 'Guardar')}
      </button>
      {feedback && <span className="save-toast" role="status">{feedback}</span>}
    </span>
  );
}

export function CompareButton({ item }: { item: CompareItem }) {
  const [active, setActive] = useState(() => isCompared(item));
  return (
    <button className={`preference-action ${active ? 'active' : ''}`} type="button" onClick={() => setActive(toggleCompare(item).some((entry) => entry.projectSlug === item.projectSlug && entry.lotId === item.lotId))} aria-pressed={active}>
      <Scale size={16} aria-hidden="true" /> {active ? 'Comparando' : 'Comparar'}
    </button>
  );
}

export function ShareButton({ title, text }: { title: string; text?: string }) {
  const [feedback, setFeedback] = useState('');

  async function handleShare() {
    const url = window.location.href;
    try {
      if (navigator.share) {
        await navigator.share({ title, text, url });
      } else {
        await navigator.clipboard.writeText(url);
        setFeedback('Enlace copiado.');
        window.setTimeout(() => setFeedback(''), 1800);
      }
    } catch {
      setFeedback('No se pudo compartir.');
      window.setTimeout(() => setFeedback(''), 1800);
    }
  }

  return (
    <span className="preference-wrap">
      <button className="preference-action" type="button" onClick={handleShare}>
        <Share2 size={16} aria-hidden="true" /> Compartir
      </button>
      {feedback && <span className="save-toast" role="status">{feedback}</span>}
    </span>
  );
}
