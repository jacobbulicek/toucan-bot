import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { api } from "./api";

describe("api client", () => {
  const realFetch = globalThis.fetch;

  beforeEach(() => {
    globalThis.fetch = vi.fn();
  });

  afterEach(() => {
    globalThis.fetch = realFetch;
    vi.restoreAllMocks();
  });

  function mockOk(body: unknown, status = 200) {
    (globalThis.fetch as ReturnType<typeof vi.fn>).mockResolvedValueOnce({
      ok: true,
      status,
      json: async () => body,
      text: async () => "",
    } as Response);
  }

  function mockError(status: number, body = "boom") {
    (globalThis.fetch as ReturnType<typeof vi.fn>).mockResolvedValueOnce({
      ok: false,
      status,
      json: async () => ({}),
      text: async () => body,
    } as Response);
  }

  it("statsToday hits /api/stats and returns body", async () => {
    mockOk({ warningsToday: 3, kicksToday: 0, joinsToday: 0 });
    const result = await api.statsToday();
    expect(result).toEqual({ warningsToday: 3, kicksToday: 0, joinsToday: 0 });
    const [url] = (globalThis.fetch as ReturnType<typeof vi.fn>).mock.calls[0];
    expect(url).toBe(`${api.baseUrl}/api/stats`);
  });

  it("warningsByDay passes the days query param", async () => {
    mockOk([]);
    await api.warningsByDay(14);
    const [url] = (globalThis.fetch as ReturnType<typeof vi.fn>).mock.calls[0];
    expect(url).toBe(`${api.baseUrl}/api/stats/warnings-by-day?days=14`);
  });

  it("warningsByDay defaults to 7 days when omitted", async () => {
    mockOk([]);
    await api.warningsByDay();
    const [url] = (globalThis.fetch as ReturnType<typeof vi.fn>).mock.calls[0];
    expect(url).toBe(`${api.baseUrl}/api/stats/warnings-by-day?days=7`);
  });

  it("listWarnings URL-encodes the discord id", async () => {
    mockOk([]);
    await api.listWarnings("foo/bar baz");
    const [url] = (globalThis.fetch as ReturnType<typeof vi.fn>).mock.calls[0];
    expect(url).toBe(`${api.baseUrl}/api/users/foo%2Fbar%20baz/warnings`);
  });

  it("createWarning sends POST with JSON body and returns parsed response", async () => {
    const body = { id: 9, discordUserId: "u1", reason: "x", moderatorId: "m", createdAt: "2026-01-01T00:00:00Z" };
    mockOk(body, 201);
    const result = await api.createWarning("u1", { reason: "x", moderatorId: "m" });
    expect(result).toEqual(body);
    const [, init] = (globalThis.fetch as ReturnType<typeof vi.fn>).mock.calls[0];
    expect(init.method).toBe("POST");
    expect(JSON.parse(init.body)).toEqual({ reason: "x", moderatorId: "m" });
    const headers = init.headers as Record<string, string>;
    expect(headers["Content-Type"]).toBe("application/json");
  });

  it("deleteWarning returns undefined on 204 without parsing JSON", async () => {
    (globalThis.fetch as ReturnType<typeof vi.fn>).mockResolvedValueOnce({
      ok: true,
      status: 204,
      json: async () => {
        throw new Error("should not parse");
      },
      text: async () => "",
    } as unknown as Response);

    const result = await api.deleteWarning("u1", 42);
    expect(result).toBeUndefined();
    const [, init] = (globalThis.fetch as ReturnType<typeof vi.fn>).mock.calls[0];
    expect(init.method).toBe("DELETE");
  });

  it("throws when response is not ok", async () => {
    mockError(500, "server explodey");
    await expect(api.statsToday()).rejects.toThrow(/500: server explodey/);
  });
});
