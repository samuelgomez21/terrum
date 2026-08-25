import type { ConciergeResult, LotSummary, PublicProjectCard, PublicProjectDetail } from '../../shared/types/domain';

export type FavoriteItem = { kind: 'project'; slug: string } | { kind: 'lot'; projectSlug: string; lotId: number };
export type CompareItem = { projectSlug: string; lotId: number };
export type RecentItem = { kind: 'project'; slug: string } | { kind: 'lot'; projectSlug: string; lotId: number };

const FAVORITES_KEY = 'terrum.public.favorites.v1';
const COMPARE_KEY = 'terrum.public.compare.v1';
const RECENTS_KEY = 'terrum.public.recents.v1';

function readJson<T>(key: string, fallback: T): T {
  try {
    const value = window.localStorage.getItem(key);
    return value ? (JSON.parse(value) as T) : fallback;
  } catch {
    return fallback;
  }
}

function writeJson<T>(key: string, value: T) {
  window.localStorage.setItem(key, JSON.stringify(value));
  window.dispatchEvent(new Event('terrum-public-preferences'));
}

export function onPublicPreferencesChange(callback: () => void) {
  window.addEventListener('terrum-public-preferences', callback);
  window.addEventListener('storage', callback);
  return () => {
    window.removeEventListener('terrum-public-preferences', callback);
    window.removeEventListener('storage', callback);
  };
}

function isSameFavorite(a: FavoriteItem, b: FavoriteItem) {
  if (a.kind !== b.kind) return false;
  if (a.kind === 'project' && b.kind === 'project') return a.slug === b.slug;
  if (a.kind === 'lot' && b.kind === 'lot') return a.projectSlug === b.projectSlug && a.lotId === b.lotId;
  return false;
}

export function getFavorites() { return readJson<FavoriteItem[]>(FAVORITES_KEY, []); }
export function isFavorite(item: FavoriteItem) { return getFavorites().some((favorite) => isSameFavorite(favorite, item)); }
export function toggleFavorite(item: FavoriteItem) {
  const favorites = getFavorites();
  const next = favorites.some((favorite) => isSameFavorite(favorite, item)) ? favorites.filter((favorite) => !isSameFavorite(favorite, item)) : [...favorites, item];
  writeJson(FAVORITES_KEY, next);
  return next;
}

export function getCompareItems() { return readJson<CompareItem[]>(COMPARE_KEY, []); }
export function isCompared(item: CompareItem) { return getCompareItems().some((current) => current.projectSlug === item.projectSlug && current.lotId === item.lotId); }
export function toggleCompare(item: CompareItem) {
  const current = getCompareItems();
  const exists = current.some((entry) => entry.projectSlug === item.projectSlug && entry.lotId === item.lotId);
  const next = exists ? current.filter((entry) => !(entry.projectSlug === item.projectSlug && entry.lotId === item.lotId)) : [...current, item].slice(-4);
  writeJson(COMPARE_KEY, next);
  return next;
}

export function getRecents() { return readJson<RecentItem[]>(RECENTS_KEY, []); }
export function rememberProject(project: PublicProjectCard | PublicProjectDetail) {
  const item: RecentItem = { kind: 'project', slug: project.slug };
  writeJson(RECENTS_KEY, [item, ...getRecents().filter((recent) => !(recent.kind === 'project' && recent.slug === project.slug))].slice(0, 8));
}
export function rememberLot(projectSlug: string, lot: LotSummary | ConciergeResult) {
  const lotId = Number('id' in lot ? lot.id : lot.lotId);
  if (!lotId) return;
  const item: RecentItem = { kind: 'lot', projectSlug, lotId };
  writeJson(RECENTS_KEY, [item, ...getRecents().filter((recent) => !(recent.kind === 'lot' && recent.projectSlug === projectSlug && recent.lotId === lotId))].slice(0, 8));
}
