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

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api/v1';

export async function getPublicProjects(): Promise<ProjectSummary[]> {
  const response = await fetch(`${API_BASE_URL}/public/projects`);

  if (!response.ok) {
    throw new Error('No fue posible cargar los proyectos públicos.');
  }

  return response.json() as Promise<ProjectSummary[]>;
}

export async function login(email: string, password: string): Promise<{ tokenType: string; accessToken: string; role: string }> {
  const response = await fetch(`${API_BASE_URL}/auth/login`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ email, password }),
  });

  if (!response.ok) {
    throw new Error('Correo o contraseña incorrectos.');
  }

  return response.json() as Promise<{ tokenType: string; accessToken: string; role: string }>;
}

export async function createProject(token: string, payload: CreateProjectPayload): Promise<ProjectSummary> {
  const response = await fetch(`${API_BASE_URL}/admin/projects`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    throw new Error('No fue posible crear el proyecto. Revisa los datos o vuelve a iniciar sesión.');
  }

  return response.json() as Promise<ProjectSummary>;
}

export async function getAdminProjects(
  token: string,
  filters: { search?: string; status?: ProjectStatus | ''; page?: number; size?: number },
): Promise<PageResponse<ProjectSummary>> {
  const params = new URLSearchParams();
  if (filters.search) params.set('search', filters.search);
  if (filters.status) params.set('status', filters.status);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 10));

  const response = await fetch(`${API_BASE_URL}/admin/projects?${params.toString()}`, {
    headers: {
      Authorization: `Bearer ${token}`,
    },
  });

  if (!response.ok) {
    throw new Error('No fue posible cargar proyectos administrativos.');
  }

  return response.json() as Promise<PageResponse<ProjectSummary>>;
}

export async function registerBuyer(payload: Pick<CreateUserPayload, 'fullName' | 'email' | 'password'>): Promise<UserSummary> {
  const response = await fetch(`${API_BASE_URL}/auth/register`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    throw new Error('No fue posible registrar el comprador.');
  }

  return response.json() as Promise<UserSummary>;
}

export async function getUsers(
  token: string,
  filters: { search?: string; role?: UserRole | ''; enabled?: string; page?: number; size?: number },
): Promise<PageResponse<UserSummary>> {
  const params = new URLSearchParams();
  if (filters.search) params.set('search', filters.search);
  if (filters.role) params.set('role', filters.role);
  if (filters.enabled) params.set('enabled', filters.enabled);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 10));

  const response = await fetch(`${API_BASE_URL}/admin/users?${params.toString()}`, {
    headers: {
      Authorization: `Bearer ${token}`,
    },
  });

  if (!response.ok) {
    throw new Error('No fue posible cargar usuarios.');
  }

  return response.json() as Promise<PageResponse<UserSummary>>;
}

export async function createUser(token: string, payload: CreateUserPayload): Promise<UserSummary> {
  const response = await fetch(`${API_BASE_URL}/admin/users`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    throw new Error('No fue posible crear el usuario.');
  }

  return response.json() as Promise<UserSummary>;
}
