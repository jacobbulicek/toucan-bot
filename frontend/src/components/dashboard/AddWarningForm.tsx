import { useState, type FormEvent } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { api } from "@/lib/api";

type Props = {
  initialDiscordId: string;
  onDiscordIdChange: (id: string) => void;
};

export function AddWarningForm({ initialDiscordId, onDiscordIdChange }: Props) {
  const [discordUserId, setDiscordUserId] = useState<string>(initialDiscordId);
  const [reason, setReason] = useState<string>("");
  const [moderatorId, setModeratorId] = useState<string>("");
  const [error, setError] = useState<string | null>(null);

  const queryClient = useQueryClient();

  const submit = useMutation({
    mutationFn: () =>
      api.createWarning(discordUserId, { reason, moderatorId }),
    onSuccess: () => {
      setReason("");
      setError(null);
      queryClient.invalidateQueries({ queryKey: ["warnings", discordUserId] });
      queryClient.invalidateQueries({ queryKey: ["stats"] });
    },
    onError: (err: unknown) => {
      setError(err instanceof Error ? err.message : "Submit failed");
    },
  });

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!discordUserId.trim() || !reason.trim() || !moderatorId.trim()) {
      setError("All fields are required.");
      return;
    }
    setError(null);
    submit.mutate();
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg">Add warning</CardTitle>
        <CardDescription>
          Records a warning against a Discord user id.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form className="grid grid-cols-1 gap-4 md:grid-cols-4" onSubmit={handleSubmit}>
          <div className="space-y-1.5">
            <Label htmlFor="discord-id">Discord user id</Label>
            <Input
              id="discord-id"
              placeholder="123456789012345678"
              value={discordUserId}
              onChange={(e) => {
                setDiscordUserId(e.target.value);
                onDiscordIdChange(e.target.value);
              }}
            />
          </div>
          <div className="space-y-1.5 md:col-span-2">
            <Label htmlFor="reason">Reason</Label>
            <Input
              id="reason"
              placeholder="Spam in #general"
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
          </div>
          <div className="space-y-1.5">
            <Label htmlFor="moderator-id">Moderator id</Label>
            <Input
              id="moderator-id"
              placeholder="876543210987654321"
              value={moderatorId}
              onChange={(e) => setModeratorId(e.target.value)}
            />
          </div>
          <div className="md:col-span-4 flex items-center justify-between">
            <div className="text-sm text-destructive">{error ?? ""}</div>
            <Button type="submit" disabled={submit.isPending}>
              {submit.isPending ? "Saving..." : "Add warning"}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  );
}
