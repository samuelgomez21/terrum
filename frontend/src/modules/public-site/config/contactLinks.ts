const configuredWhatsappUrl = import.meta.env.VITE_TERRUM_WHATSAPP_URL?.trim() ?? '';
const configuredWhatsappNumber = import.meta.env.VITE_TERRUM_WHATSAPP_NUMBER?.replace(/\D/g, '') ?? '';
const configuredInstagramUrl = import.meta.env.VITE_TERRUM_INSTAGRAM_URL?.trim() ?? '';
const socialPreviewEnabled = import.meta.env.DEV && import.meta.env.VITE_TERRUM_SOCIAL_PREVIEW === 'true';
const isValidWhatsappUrl = /^https:\/\/wa\.me\//i.test(configuredWhatsappUrl);
const isValidInstagramUrl = /^https:\/\/(www\.)?instagram\.com\//i.test(configuredInstagramUrl);
const isValidWhatsappNumber = configuredWhatsappNumber.length >= 10;
const whatsappBaseUrl = isValidWhatsappUrl
  ? configuredWhatsappUrl
  : isValidWhatsappNumber
    ? `https://wa.me/${configuredWhatsappNumber}`
    : '';

export const publicContactLinks = {
  whatsappNumber: isValidWhatsappNumber ? configuredWhatsappNumber : '',
  whatsappBaseUrl,
  whatsappSupportsPrefill: !isValidWhatsappUrl && isValidWhatsappNumber,
  instagramUrl: isValidInstagramUrl ? configuredInstagramUrl : '',
  instagramLabel: import.meta.env.VITE_TERRUM_INSTAGRAM_LABEL || 'Instagram Terrum',
};

export const hasWhatsappContact = Boolean(publicContactLinks.whatsappBaseUrl);
export const hasInstagramContact = Boolean(publicContactLinks.instagramUrl);
export const canPreviewWhatsappContact = !hasWhatsappContact && socialPreviewEnabled;
export const canPreviewInstagramContact = !hasInstagramContact && socialPreviewEnabled;
export const shouldShowWhatsappContact = hasWhatsappContact || canPreviewWhatsappContact;
export const shouldShowInstagramContact = hasInstagramContact || canPreviewInstagramContact;

export function buildWhatsappUrl(message: string) {
  if (!publicContactLinks.whatsappBaseUrl) return '';
  if (!publicContactLinks.whatsappSupportsPrefill) return publicContactLinks.whatsappBaseUrl;
  return `${publicContactLinks.whatsappBaseUrl}?text=${encodeURIComponent(message)}`;
}

export function buildWhatsappUrlForNumber(phone: string, message: string) {
  const normalizedPhone = phone.replace(/\D/g, '');
  return `https://wa.me/${normalizedPhone}?text=${encodeURIComponent(message)}`;
}
