export type LotStatus = 'AVAILABLE' | 'RESERVED' | 'SOLD';
export type ProjectStatus = 'PLANNED' | 'ACTIVE' | 'SOLD_OUT';

export type LotSummary = {
  id: number;
  code: string;
  areaSquareMeters: number;
  price: number;
  status: LotStatus;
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
  }>;
};

export type UserRole = 'SUPER_ADMIN' | 'ADMIN_TERRUM' | 'VENDEDOR' | 'COMPRADOR';

export type UserSummary = {
  id: number;
  fullName: string;
  email: string;
  role: UserRole;
  enabled: boolean;
  createdAt: string;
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
  password: string;
  role: UserRole;
  enabled: boolean;
};

export type LoginResponse = {
  tokenType: string;
  accessToken: string;
  role: string;
};
