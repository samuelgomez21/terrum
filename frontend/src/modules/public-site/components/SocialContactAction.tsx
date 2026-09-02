import type { ReactNode } from 'react';
import { buildWhatsappUrl, canPreviewInstagramContact, canPreviewWhatsappContact, hasInstagramContact, hasWhatsappContact, publicContactLinks } from '../config/contactLinks';
import { InstagramBrandIcon, WhatsAppBrandIcon } from '../../shared/components/SocialIcons';

type SocialContactActionProps = {
  kind: 'whatsapp' | 'instagram';
  message?: string;
  className?: string;
  children?: ReactNode;
};

export function SocialContactAction({ kind, message = 'Hola Terrum, quiero información comercial.', className = 'secondary-action', children }: SocialContactActionProps) {
  const isWhatsapp = kind === 'whatsapp';
  const hasRealLink = isWhatsapp ? hasWhatsappContact : hasInstagramContact;
  const canPreview = isWhatsapp ? canPreviewWhatsappContact : canPreviewInstagramContact;
  const label = children ?? (isWhatsapp ? 'WhatsApp' : publicContactLinks.instagramLabel);
  const icon = isWhatsapp ? <WhatsAppBrandIcon size={16} /> : <InstagramBrandIcon size={16} />;
  const ariaLabel = isWhatsapp ? 'WhatsApp' : `Instagram ${publicContactLinks.instagramLabel}`;

  if (hasRealLink) {
    return <a className={className} href={isWhatsapp ? buildWhatsappUrl(message) : publicContactLinks.instagramUrl} target="_blank" rel="noopener noreferrer" aria-label={ariaLabel}>{icon}{label}</a>;
  }

  if (canPreview) {
    return <span className={`${className} social-preview-action`} aria-disabled="true" title="Preview visual DEV: pendiente configurar enlace real">{icon}{label}</span>;
  }

  return null;
}
