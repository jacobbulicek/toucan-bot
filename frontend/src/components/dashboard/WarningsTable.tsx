import { useMemo, useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { ArrowDown, ArrowUp, ArrowUpDown, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { api, type Warning } from "@/lib/api";

type SortKey = keyof Pick<
  Warning,
  "discordUserId" | "reason" | "moderatorId" | "createdAt"
>;

type SortDir = "asc" | "desc";

type Props = {
  warnings: Warning[];
  discordId: string;
};

const COLUMNS: { key: SortKey; label: string }[] = [
  { key: "discordUserId", label: "Discord ID" },
  { key: "reason", label: "Reason" },
  { key: "moderatorId", label: "Moderator" },
  { key: "createdAt", label: "Created" },
];

function compareBy(a: Warning, b: Warning, key: SortKey): number {
  const av = a[key];
  const bv = b[key];
  if (av < bv) return -1;
  if (av > bv) return 1;
  return 0;
}

export function WarningsTable({ warnings, discordId }: Props) {
  const [sortKey, setSortKey] = useState<SortKey>("createdAt");
  const [sortDir, setSortDir] = useState<SortDir>("desc");

  const queryClient = useQueryClient();

  const remove = useMutation({
    mutationFn: (id: number) => api.deleteWarning(discordId, id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["warnings", discordId] });
      queryClient.invalidateQueries({ queryKey: ["stats"] });
    },
  });

  const sorted = useMemo(() => {
    const copy = [...warnings];
    copy.sort((a, b) => {
      const cmp = compareBy(a, b, sortKey);
      return sortDir === "asc" ? cmp : -cmp;
    });
    return copy;
  }, [warnings, sortKey, sortDir]);

  function onHeaderClick(key: SortKey) {
    if (key === sortKey) {
      setSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setSortKey(key);
      setSortDir("asc");
    }
  }

  function renderSortIcon(key: SortKey) {
    if (key !== sortKey) {
      return <ArrowUpDown className="ml-1 inline h-3 w-3 opacity-50" />;
    }
    return sortDir === "asc" ? (
      <ArrowUp className="ml-1 inline h-3 w-3" />
    ) : (
      <ArrowDown className="ml-1 inline h-3 w-3" />
    );
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg">Recent warnings</CardTitle>
        <CardDescription>
          {warnings.length} warning{warnings.length === 1 ? "" : "s"} for this user
        </CardDescription>
      </CardHeader>
      <CardContent>
        <Table>
          <TableHeader>
            <TableRow>
              {COLUMNS.map((col) => (
                <TableHead key={col.key}>
                  <button
                    type="button"
                    className="inline-flex items-center text-left hover:text-foreground"
                    onClick={() => onHeaderClick(col.key)}
                  >
                    {col.label}
                    {renderSortIcon(col.key)}
                  </button>
                </TableHead>
              ))}
              <TableHead className="w-12 text-right">Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {sorted.length === 0 ? (
              <TableRow>
                <TableCell colSpan={5} className="text-center text-muted-foreground">
                  No warnings yet for this user.
                </TableCell>
              </TableRow>
            ) : (
              sorted.map((w) => (
                <TableRow key={w.id}>
                  <TableCell className="font-mono text-xs">{w.discordUserId}</TableCell>
                  <TableCell>{w.reason}</TableCell>
                  <TableCell className="font-mono text-xs">{w.moderatorId}</TableCell>
                  <TableCell className="text-xs text-muted-foreground">
                    {new Date(w.createdAt).toLocaleString()}
                  </TableCell>
                  <TableCell className="text-right">
                    <Button
                      variant="ghost"
                      size="icon"
                      aria-label="Delete warning"
                      disabled={remove.isPending}
                      onClick={() => remove.mutate(w.id)}
                    >
                      <Trash2 className="h-4 w-4" />
                    </Button>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  );
}
