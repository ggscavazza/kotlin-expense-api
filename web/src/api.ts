export type Currency = "BRL" | "EUR" | "GBP" | "USD";
export type AccountType = "CHECKING" | "SAVINGS" | "CREDIT_CARD" | "CASH";
export type TransactionType = "INCOME" | "EXPENSE";

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: { id: string; email: string; fullName: string };
}

export interface Account {
  id: string;
  name: string;
  type: AccountType;
  currency: Currency;
  openingBalance: number;
  currentBalance: number;
}

export interface Category {
  id: string;
  name: string;
  isDefault: boolean;
}

export interface Transaction {
  id: string;
  accountId: string;
  categoryId: string;
  type: TransactionType;
  amount: number;
  description: string;
  occurredOn: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface GoalProgress {
  categoryId: string;
  categoryName: string;
  limit: number;
  spent: number;
  remaining: number;
  percentUsed: number;
  exceeded: boolean;
}

export interface SummaryResponse {
  month: string;
  totalIncome: number;
  totalExpenses: number;
  netCashFlow: number;
  accounts: Account[];
  goals: GoalProgress[];
}

const STORAGE_KEY = "expense_pwa_session";

export function loadSession(): AuthResponse | null {
  const raw = localStorage.getItem(STORAGE_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as AuthResponse;
  } catch {
    localStorage.removeItem(STORAGE_KEY);
    return null;
  }
}

export function saveSession(session: AuthResponse | null) {
  if (!session) {
    localStorage.removeItem(STORAGE_KEY);
  } else {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  }
}

async function rawRequest<T>(path: string, init: RequestInit = {}, token?: string): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body) {
    headers.set("Content-Type", "application/json");
  }
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  const response = await fetch(path, { ...init, headers });
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const problem = (await response.json()) as { detail?: string; title?: string };
      message = problem.detail || problem.title || message;
    } catch {
      // keep fallback message
    }
    throw Object.assign(new Error(message), { status: response.status });
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export async function apiRequest<T>(
  path: string,
  init: RequestInit,
  session: AuthResponse,
  onSessionUpdate: (next: AuthResponse | null) => void,
): Promise<T> {
  try {
    return await rawRequest<T>(path, init, session.accessToken);
  } catch (err) {
    const status = (err as { status?: number }).status;
    if (status !== 401) throw err;
    try {
      const refreshed = await rawRequest<AuthResponse>("/api/v1/auth/refresh", {
        method: "POST",
        body: JSON.stringify({ refreshToken: session.refreshToken }),
      });
      saveSession(refreshed);
      onSessionUpdate(refreshed);
      return await rawRequest<T>(path, init, refreshed.accessToken);
    } catch {
      saveSession(null);
      onSessionUpdate(null);
      throw err;
    }
  }
}

export const authApi = {
  register: (email: string, password: string, fullName: string) =>
    rawRequest<AuthResponse>("/api/v1/auth/register", {
      method: "POST",
      body: JSON.stringify({ email, password, fullName }),
    }),
  login: (email: string, password: string) =>
    rawRequest<AuthResponse>("/api/v1/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    }),
  logout: (refreshToken: string) =>
    rawRequest<void>("/api/v1/auth/logout", {
      method: "POST",
      body: JSON.stringify({ refreshToken }),
    }),
};
