export function setPageMetadata(title: string, description?: string | null) {
  document.title = title;

  if (!description) return;

  let metaDescription = document.querySelector<HTMLMetaElement>('meta[name="description"]');
  if (!metaDescription) {
    metaDescription = document.createElement('meta');
    metaDescription.name = 'description';
    document.head.appendChild(metaDescription);
  }

  metaDescription.content = description;
}
