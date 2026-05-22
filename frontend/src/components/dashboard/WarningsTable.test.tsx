import { describe, expect, it, vi, beforeEach, afterEach } from "vitest";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { WarningsTable } from "./WarningsTable";
import { api, type Warning } from "@/lib/api";

function wrapper(client: QueryClient) {
  return function Wrapper({ children }: { children: React.ReactNode }) {
    return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  };
}

function makeClient() {
  return new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
}

const SAMPLE: Warning[] = [
  { id: 1, discordUserId: "u1", reason: "spam",  moderatorId: "modA", createdAt: "2026-01-01T00:00:00Z" },
  { id: 2, discordUserId: "u1", reason: "rude",  moderatorId: "modB", createdAt: "2026-01-02T00:00:00Z" },
  { id: 3, discordUserId: "u1", reason: "noise", moderatorId: "modC", createdAt: "2026-01-03T00:00:00Z" },
];

describe("WarningsTable", () => {
  beforeEach(() => {
    vi.spyOn(api, "deleteWarning").mockResolvedValue(undefined);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("shows an empty-state row when no warnings", () => {
    render(<WarningsTable warnings={[]} discordId="u1" />, { wrapper: wrapper(makeClient()) });
    expect(screen.getByText(/no warnings yet for this user/i)).toBeInTheDocument();
  });

  it("renders one row per warning with reason and moderator", () => {
    render(<WarningsTable warnings={SAMPLE} discordId="u1" />, { wrapper: wrapper(makeClient()) });
    expect(screen.getByText("spam")).toBeInTheDocument();
    expect(screen.getByText("rude")).toBeInTheDocument();
    expect(screen.getByText("noise")).toBeInTheDocument();
    expect(screen.getByText("modA")).toBeInTheDocument();
  });

  it("toggles createdAt sort direction when its header is clicked", async () => {
    const user = userEvent.setup();
    render(<WarningsTable warnings={SAMPLE} discordId="u1" />, { wrapper: wrapper(makeClient()) });

    const reasons = () =>
      screen.getAllByRole("row")
        .slice(1)
        .map((row) => within(row).getAllByRole("cell")[1].textContent);

    expect(reasons()).toEqual(["noise", "rude", "spam"]);

    await user.click(screen.getByRole("button", { name: /created/i }));
    expect(reasons()).toEqual(["spam", "rude", "noise"]);
  });

  it("sorts by reason ascending when the reason header is clicked", async () => {
    const user = userEvent.setup();
    render(<WarningsTable warnings={SAMPLE} discordId="u1" />, { wrapper: wrapper(makeClient()) });

    await user.click(screen.getByRole("button", { name: /reason/i }));

    const reasons = screen.getAllByRole("row")
      .slice(1)
      .map((row) => within(row).getAllByRole("cell")[1].textContent);
    expect(reasons).toEqual(["noise", "rude", "spam"]);
  });

  it("calls api.deleteWarning when the trash button is clicked", async () => {
    const user = userEvent.setup();
    render(<WarningsTable warnings={SAMPLE} discordId="u1" />, { wrapper: wrapper(makeClient()) });

    const [firstDelete] = screen.getAllByRole("button", { name: /delete warning/i });
    await user.click(firstDelete);

    expect(api.deleteWarning).toHaveBeenCalledTimes(1);
    const [discordId, id] = (api.deleteWarning as ReturnType<typeof vi.fn>).mock.calls[0];
    expect(discordId).toBe("u1");
    expect(typeof id).toBe("number");
  });
});
