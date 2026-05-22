import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { api } from "@/lib/api";

function useElapsedSince(startMs: number) {
  const [now, setNow] = useState<number>(() => Date.now());
  useEffect(() => {
    const id = window.setInterval(() => setNow(Date.now()), 1000);
    return () => window.clearInterval(id);
  }, []);
  const seconds = Math.max(0, Math.floor((now - startMs) / 1000));
  const h = Math.floor(seconds / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  const s = seconds % 60;
  const pad = (n: number) => n.toString().padStart(2, "0");
  return `${pad(h)}:${pad(m)}:${pad(s)}`;
}

export function ServerCard() {
  const [mountedAt] = useState<number>(() => Date.now());
  const uptime = useElapsedSince(mountedAt);

  const health = useQuery({
    queryKey: ["health"],
    queryFn: () => api.health(),
    refetchInterval: 10_000,
  });

  const info = useQuery({
    queryKey: ["info"],
    queryFn: () => api.info(),
  });

  const status = health.data?.status ?? (health.isError ? "DOWN" : "loading");
  const version = info.data?.app?.version ?? "unknown";

  const statusClass =
    status === "UP"
      ? "text-emerald-400"
      : status === "loading"
        ? "text-muted-foreground"
        : "text-red-400";

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg">Server</CardTitle>
        <CardDescription>Backend connection</CardDescription>
      </CardHeader>
      <CardContent className="grid grid-cols-3 gap-4 text-sm">
        <div>
          <div className="text-muted-foreground">Status</div>
          <div className={`font-mono text-base ${statusClass}`}>{status}</div>
        </div>
        <div>
          <div className="text-muted-foreground">Version</div>
          <div className="font-mono text-base">{version}</div>
        </div>
        <div>
          <div className="text-muted-foreground">Session uptime</div>
          <div className="font-mono text-base">{uptime}</div>
        </div>
      </CardContent>
    </Card>
  );
}
