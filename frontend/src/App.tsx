import { useEffect, useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Header } from "@/components/dashboard/Header";
import { ServerCard } from "@/components/dashboard/ServerCard";
import { StatsRow } from "@/components/dashboard/StatsRow";
import { WarningsTable } from "@/components/dashboard/WarningsTable";
import { AddWarningForm } from "@/components/dashboard/AddWarningForm";
import { ApiKeyGate } from "@/components/dashboard/ApiKeyGate";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { api, getApiKey, UNAUTHORIZED_EVENT } from "@/lib/api";

function Dashboard() {
  const [discordId, setDiscordId] = useState<string>("");

  const warnings = useQuery({
    queryKey: ["warnings", discordId],
    queryFn: () => api.listWarnings(discordId),
    enabled: discordId.trim().length > 0,
  });

  return (
    <div className="min-h-screen bg-background text-foreground">
      <div className="container py-8 space-y-6">
        <Header />

        <ServerCard />

        <StatsRow />

        <Card>
          <CardHeader>
            <CardTitle className="text-lg">Lookup user</CardTitle>
            <CardDescription>
              Enter a Discord user id to view their warning history.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <div className="max-w-md space-y-1.5">
              <Label htmlFor="lookup-id">Discord user id</Label>
              <Input
                id="lookup-id"
                placeholder="123456789012345678"
                value={discordId}
                onChange={(e) => setDiscordId(e.target.value)}
              />
            </div>
          </CardContent>
        </Card>

        {discordId.trim().length > 0 ? (
          <WarningsTable
            warnings={warnings.data ?? []}
            discordId={discordId}
          />
        ) : null}

        <AddWarningForm
          initialDiscordId={discordId}
          onDiscordIdChange={setDiscordId}
        />
      </div>
    </div>
  );
}

export default function App() {
  const [authed, setAuthed] = useState<boolean>(() => getApiKey() !== null);
  const queryClient = useQueryClient();

  useEffect(() => {
    function handleUnauthorized() {
      queryClient.clear();
      setAuthed(false);
    }
    window.addEventListener(UNAUTHORIZED_EVENT, handleUnauthorized);
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, handleUnauthorized);
  }, [queryClient]);

  if (!authed) {
    return <ApiKeyGate onConnected={() => setAuthed(true)} />;
  }

  return <Dashboard />;
}
