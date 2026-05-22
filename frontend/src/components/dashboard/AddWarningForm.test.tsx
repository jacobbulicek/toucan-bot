import { describe, expect, it, vi, beforeEach, afterEach } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AddWarningForm } from "./AddWarningForm";
import { api } from "@/lib/api";

function makeClient() {
  return new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
}

function renderForm(props?: Partial<React.ComponentProps<typeof AddWarningForm>>) {
  const onDiscordIdChange = props?.onDiscordIdChange ?? vi.fn();
  const initialDiscordId = props?.initialDiscordId ?? "u1";
  return {
    onDiscordIdChange,
    ...render(
      <QueryClientProvider client={makeClient()}>
        <AddWarningForm
          initialDiscordId={initialDiscordId}
          onDiscordIdChange={onDiscordIdChange}
        />
      </QueryClientProvider>
    ),
  };
}

describe("AddWarningForm", () => {
  beforeEach(() => {
    vi.spyOn(api, "createWarning").mockResolvedValue({
      id: 1,
      discordUserId: "u1",
      reason: "noise",
      moderatorId: "mod1",
      createdAt: "2026-01-01T00:00:00Z",
    });
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("shows a validation error and does not submit when fields are blank", async () => {
    const user = userEvent.setup();
    renderForm({ initialDiscordId: "" });

    await user.click(screen.getByRole("button", { name: /add warning/i }));

    expect(screen.getByText(/all fields are required/i)).toBeInTheDocument();
    expect(api.createWarning).not.toHaveBeenCalled();
  });

  it("submits the form and resets the reason field on success", async () => {
    const user = userEvent.setup();
    renderForm({ initialDiscordId: "u1" });

    await user.type(screen.getByLabelText(/reason/i), "noise");
    await user.type(screen.getByLabelText(/moderator id/i), "mod1");
    await user.click(screen.getByRole("button", { name: /add warning/i }));

    await waitFor(() => {
      expect(api.createWarning).toHaveBeenCalledWith("u1", {
        reason: "noise",
        moderatorId: "mod1",
      });
    });

    await waitFor(() => {
      expect((screen.getByLabelText(/reason/i) as HTMLInputElement).value).toBe("");
    });
  });

  it("notifies the parent when the discord id input changes", async () => {
    const user = userEvent.setup();
    const onDiscordIdChange = vi.fn();
    renderForm({ initialDiscordId: "", onDiscordIdChange });

    await user.type(screen.getByLabelText(/discord user id/i), "abc");

    expect(onDiscordIdChange).toHaveBeenCalled();
    expect(onDiscordIdChange.mock.calls.at(-1)?.[0]).toBe("abc");
  });
});
