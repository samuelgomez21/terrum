export type LotStatus = 'AVAILABLE' | 'RESERVED' | 'SOLD';
export type ProjectStatus = 'PLANNED' | 'ACTIVE' | 'SOLD_OUT';

export type LotSummary = {
  id: number;
  code: string;
  areaSquareMeters: number;
  price: number;
  status: LotStatus;
  topography?: string | null;
  commercialNote?: string | null;
};

export type ProjectMediaType = 'COVER' | 'GALLERY_IMAGE' | 'PLAN';
export type ProjectMediaFileKind = 'IMAGE' | 'PDF';

export type ProjectMedia = {
  id: number;
  type: ProjectMediaType;
  url: string;
  originalFilename: string | null;
  contentType: string | null;
  fileKind: ProjectMediaFileKind;
  sizeBytes: number | null;
  sortOrder: number;
};

export type ProjectMediaCollection = {
  cover: ProjectMedia | null;
  gallery: ProjectMedia[];
  plan: ProjectMedia | null;
};

export type AdminLot = LotSummary & {
  projectId: number;
  projectName: string;
};

export type PublicProjectLots = {
  projectId: number;
  projectSlug: string;
  projectName: string;
  availableLots: number;
  reservedLots: number;
  soldLots: number;
  lots: PageResponse<LotSummary>;
};

export type ProjectSummary = {
  id: number;
  slug: string;
  name: string;
  location: string;
  shortDescription: string | null;
  description: string;
  status: ProjectStatus;
  startingPrice: number;
  areaRange: string;
  availableLots: number;
  mainImageUrl: string | null;
  featured: boolean;
  published?: boolean;
  sortOrder?: number;
  metaTitle?: string | null;
  metaDescription?: string | null;
  media?: ProjectMediaCollection | null;
  lots: LotSummary[];
};

export type PublicProjectCard = Omit<ProjectSummary, 'description' | 'lots' | 'published' | 'sortOrder' | 'metaTitle' | 'metaDescription'>;

export type PublicProjectDetail = Omit<ProjectSummary, 'lots' | 'published' | 'sortOrder'> & {
  metaTitle: string | null;
  metaDescription: string | null;
};

export type CreateProjectPayload = {
  name: string;
  location: string;
  description: string;
  status: ProjectStatus;
  startingPrice: number;
  areaRange: string;
  shortDescription?: string;
  featured?: boolean;
  published?: boolean;
  sortOrder?: number;
  mainImageUrl?: string;
  metaTitle?: string;
  metaDescription?: string;
  lots: Array<{
    code: string;
    areaSquareMeters: number;
    price: number;
    status: LotStatus;
    topography?: string;
    commercialNote?: string;
  }>;
};

export type UpdateProjectPayload = Omit<CreateProjectPayload, 'lots'>;

export type UpsertLotPayload = {
  code: string;
  areaSquareMeters: number;
  price: number;
  status: LotStatus;
  topography?: string;
  commercialNote?: string;
};

export type LeadStatus = 'NEW' | 'CONTACTED' | 'INTERESTED' | 'DISCARDED';

export type CreateLeadPayload = {
  fullName: string;
  phone: string;
  email?: string;
  message?: string;
  source?: string;
  projectId?: number;
  lotId?: number;
};

export type PublicLeadResponse = {
  id: number;
  message: string;
};

export type AdminLead = {
  id: number;
  fullName: string;
  phone: string;
  email: string | null;
  message: string | null;
  source: string;
  status: LeadStatus;
  projectId: number | null;
  projectName: string | null;
  lotId: number | null;
  lotCode: string | null;
  createdAt: string;
};

export type AdminDashboard = {
  totalProjects: number;
  availableLots: number;
  reservedLots: number;
  soldLots: number;
  newLeads: number;
};

export type UserRole = 'SUPER_ADMIN' | 'ADMIN_TERRUM' | 'VENDEDOR' | 'COMPRADOR';

export type UserSummary = {
  id: number;
  fullName: string;
  email: string;
  role: UserRole;
  enabled: boolean;
  createdAt: string;
  invitationStatus?: string;
};

export type PageResponse<T> = {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export type CreateUserPayload = {
  fullName: string;
  email: string;
  password?: string;
  role: UserRole;
  enabled: boolean;
};

export type LoginResponse = {
  tokenType: string | null;
  accessToken: string | null;
  role: string | null;
  requiresTwoFactor: boolean;
  challengeId: string | null;
  challengeExpiresAt: string | null;
};

export type MeResponse = { id: number; fullName: string; email: string; role: UserRole; enabled: boolean };

export type ConciergeIntent = Record<string, unknown> | null;

export type ConciergeFilter = {
  key: string;
  label: string;
  value: string;
};

export type ConciergeQuickReply = {
  label: string;
  message: string;
};

export type ConciergeResult = {
  type: string;
  projectId: number;
  projectName: string;
  projectSlug: string;
  location: string | null;
  imageUrl: string | null;
  lotId: number | null;
  lotCode: string | null;
  areaSquareMeters: number | null;
  price: number | null;
  pricePerSquareMeter: number | null;
  status: LotStatus | null;
  topography: string | null;
  commercialNote: string | null;
  available: boolean;
};

export type ConciergeResponse = {
  sessionId: string;
  message: string;
  decision: 'ASK_NEXT' | 'SEARCH' | 'SHOW_RESULTS' | 'REFINE';
  intent: ConciergeIntent;
  filters: ConciergeFilter[];
  nextQuestion: string | null;
  quickReplies: ConciergeQuickReply[];
  results: ConciergeResult[];
  exactMatch: boolean;
  zeroResults: boolean;
  fallbackUsed: boolean;
  suggestions: string[];
  page: { page: number; size: number; totalElements: number; totalPages: number };
};
