import { useQuery } from "@tanstack/react-query";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { api } from "@/lib/api";

type TileProps = {
  label: string;
  value: number | string;
  hint?: string;
};

function Tile({ label, value, hint }: TileProps) {
  return (
    <Card>
      <CardHeader className="pb-2">
        <CardDescription>{label}</CardDescription>
        <CardTitle className="text-3xl font-semibold tabular-nums">
          {value}
        </CardTitle>
      </CardHeader>
      {hint ? (
        <CardContent className="pt-0 text-xs text-muted-foreground">
          {hint}
        </CardContent>
      ) : null}
    </Card>
  );
}

export function StatsRow() {
  const stats = useQuery({
    queryKey: ["stats", "today"],
    queryFn: () => api.statsToday(),
    refetchInterval: 30_000,
  });

  const byDay = useQuery({
    queryKey: ["stats", "warnings-by-day", 7],
    queryFn: () => api.warningsByDay(7),
    refetchInterval: 60_000,
  });

  const data = byDay.data ?? [];
  const stub = "stub, awaiting bot event logging";

  return (
    <div className="grid grid-cols-1 gap-4 md:grid-cols-4">
      <Tile
        label="Warnings today"
        value={stats.data?.warningsToday ?? 0}
      />
      <Tile
        label="Kicks today"
        value={stats.data?.kicksToday ?? 0}
        hint={stub}
      />
      <Tile
        label="Joins today"
        value={stats.data?.joinsToday ?? 0}
        hint={stub}
      />
      <Card className="md:col-span-1">
        <CardHeader className="pb-2">
          <CardDescription>Warnings per day</CardDescription>
          <CardTitle className="text-base font-medium">Last 7 days</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="h-32 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data} margin={{ top: 4, right: 4, left: 0, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="hsl(var(--border))" />
                <XAxis
                  dataKey="date"
                  tickFormatter={(d: string) => d.slice(5)}
                  stroke="hsl(var(--muted-foreground))"
                  fontSize={10}
                />
                <YAxis
                  allowDecimals={false}
                  stroke="hsl(var(--muted-foreground))"
                  fontSize={10}
                  width={24}
                />
                <Tooltip
                  contentStyle={{
                    background: "hsl(var(--popover))",
                    border: "1px solid hsl(var(--border))",
                    color: "hsl(var(--popover-foreground))",
                    fontSize: 12,
                  }}
                  cursor={{ fill: "hsl(var(--accent))", opacity: 0.2 }}
                />
                <Bar dataKey="count" fill="hsl(var(--primary))" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
