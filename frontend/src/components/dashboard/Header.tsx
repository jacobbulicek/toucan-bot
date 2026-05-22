import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api";

export function Header() {
  const { data } = useQuery({
    queryKey: ["info"],
    queryFn: () => api.info(),
  });

  const version = data?.app?.version ?? "unknown";
  const name = data?.app?.name ?? "Toucan Bot";

  return (
    <header className="flex items-center justify-between border-b border-border pb-4">
      <div className="flex items-center gap-3">
        <span aria-hidden className="text-3xl">
          {"🦤"}
        </span>
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">
            {name} Dashboard
          </h1>
          <p className="text-sm text-muted-foreground">
            Moderation control panel
          </p>
        </div>
      </div>
      <div className="text-right text-sm text-muted-foreground">
        <div>version</div>
        <div className="font-mono text-foreground">{version}</div>
      </div>
    </header>
  );
}
