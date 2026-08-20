// Canales temporales: reemplazar por el número y perfil oficiales de Terrum cuando estén definidos.
const placeholderWhatsappNumber = '570000000000';
const placeholderInstagramUrl = 'https://www.instagram.com/terrum.placeholder';

export const publicContactLinks = {
  whatsappNumber: placeholderWhatsappNumber,
  whatsappBaseUrl: `https://wa.me/${placeholderWhatsappNumber}`,
  instagramUrl: placeholderInstagramUrl,
  instagramLabel: '@terrum.placeholder',
};

export function buildWhatsappUrl(message: string) {
  return `${publicContactLinks.whatsappBaseUrl}?text=${encodeURIComponent(message)}`;
}

export function buildWhatsappUrlForNumber(phone: string, message: string) {
  const normalizedPhone = phone.replace(/\D/g, '');
  return `https://wa.me/${normalizedPhone}?text=${encodeURIComponent(message)}`;
}
