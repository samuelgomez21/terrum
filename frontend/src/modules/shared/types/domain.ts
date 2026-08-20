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
  name: string;
  location: string;
  description: string;
  status: ProjectStatus;
  startingPrice: number;
  areaRange: string;
  availableLots: number;
  lots: LotSummary[];
};

export type CreateProjectPayload = {
  name: string;
  location: string;
  description: string;
  status: ProjectStatus;
  startingPrice: number;
  areaRange: string;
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
