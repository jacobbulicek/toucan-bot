export type Warning = {
  id: number;
  discordUserId: string;
  reason: string;
  moderatorId: string;
  createdAt: string;
};

export type CreateWarningRequest = {
  reason: string;
  moderatorId: string;
};

export type StatsResponse = {
  warningsToday: number;
  kicksToday: number;
  joinsToday: number;
};

export type DailyCount = {
  date: string;
  count: number;
};

export type HealthResponse = {
  status: string;
  components?: Record<string, unknown>;
};

export type InfoResponse = {
  app?: {
    name?: string;
    version?: string;
  };
};

const BASE_URL: string =
  (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? "http://localhost:8080";

const API_KEY_STORAGE_KEY = "toucan_api_key";
export const UNAUTHORIZED_EVENT = "toucan-unauthorized";

export function getApiKey(): string | null {
  return sessionStorage.getItem(API_KEY_STORAGE_KEY);
}

export function setApiKey(key: string): void {
  sessionStorage.setItem(API_KEY_STORAGE_KEY, key);
}

export function clearApiKey(): void {
  sessionStorage.removeItem(API_KEY_STORAGE_KEY);
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const apiKey = getApiKey();
  const response = await fetch(`${BASE_URL}${path}`, {
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
      ...(apiKey ? { Authorization: `Bearer ${apiKey}` } : {}),
      ...(init?.headers ?? {}),
    },
    ...init,
  });

  if (response.status === 401) {
    clearApiKey();
    window.dispatchEvent(new Event(UNAUTHORIZED_EVENT));
    throw new Error(`Request to ${path} failed with 401: unauthorized`);
  }

  if (!response.ok) {
    const text = await response.text().catch(() => "");
    throw new Error(`Request to ${path} failed with ${response.status}: ${text}`);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

export const api = {
  baseUrl: BASE_URL,

  health(): Promise<HealthResponse> {
    return request<HealthResponse>("/actuator/health");
  },

  info(): Promise<InfoResponse> {
    return request<InfoResponse>("/actuator/info");
  },

  statsToday(): Promise<StatsResponse> {
    return request<StatsResponse>("/api/stats");
  },

  warningsByDay(days: number = 7): Promise<DailyCount[]> {
    return request<DailyCount[]>(`/api/stats/warnings-by-day?days=${days}`);
  },

  listWarnings(discordId: string): Promise<Warning[]> {
    return request<Warning[]>(`/api/users/${encodeURIComponent(discordId)}/warnings`);
  },

  createWarning(discordId: string, body: CreateWarningRequest): Promise<Warning> {
    return request<Warning>(`/api/users/${encodeURIComponent(discordId)}/warnings`, {
      method: "POST",
      body: JSON.stringify(body),
    });
  },

  deleteWarning(discordId: string, id: number): Promise<void> {
    return request<void>(
      `/api/users/${encodeURIComponent(discordId)}/warnings/${id}`,
      { method: "DELETE" }
    );
  },
};
