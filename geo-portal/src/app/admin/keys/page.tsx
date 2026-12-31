"use client";

import { useEffect, useState } from "react";
import { toast } from "sonner";
import { useI18n } from "@/lib/i18n";
import { api } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Badge } from "@/components/ui/badge";
import { Switch } from "@/components/ui/switch";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Card, CardContent } from "@/components/ui/card";

interface AdminKey {
  id: string;
  userId: string;
  username: string | null;
  name: string;
  keyPrefix: string;
  status: number;
  lastUsedAt: string | null;
  createTime: string;
}

interface Paged<T> {
  total: number;
  pageNum: number;
  pageSize: number;
  records: T[];
}

export default function AdminKeysPage() {
  const { t } = useI18n();
  const [data, setData] = useState<Paged<AdminKey> | null>(null);
  const [username, setUsername] = useState("");
  const [page, setPage] = useState(1);

  async function load() {
    const name = username.trim();
    setData(await api<Paged<AdminKey>>(`/portal/admin/keys?pageNum=${page}&pageSize=15${name ? `&username=${encodeURIComponent(name)}` : ""}`).catch(() => null));
  }

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [page]);

  async function toggle(k: AdminKey) {
    await api(`/portal/admin/keys/${k.id}/status`, { method: "PUT", body: { status: k.status === 1 ? 0 : 1 } });
    toast.success(t.common.save + " ✓");
    load();
  }

  const totalPages = data ? Math.max(1, Math.ceil(data.total / data.pageSize)) : 1;

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold">{t.admin.keys}</h1>
        <div className="flex w-56 items-center gap-2">
          <Input className="h-8" placeholder={t.common.username} value={username} onChange={(e) => setUsername(e.target.value)} />
          <Button variant="outline" size="sm" onClick={() => (setPage(1), load())}>{t.common.search}</Button>
        </div>
      </div>

      <Card>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t.console.keyName}</TableHead>
                <TableHead>{t.common.username}</TableHead>
                <TableHead>Key</TableHead>
                <TableHead>{t.common.status}</TableHead>
                <TableHead>{t.console.lastUsed}</TableHead>
                <TableHead className="text-right">{t.common.actions}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {data?.records.map((k) => (
                <TableRow key={k.id}>
                  <TableCell className="font-medium">{k.name}</TableCell>
                  <TableCell>
                    <div className="font-medium">{k.username ?? "—"}</div>
                    <div className="font-mono text-[10px] text-muted-foreground">{k.userId}</div>
                  </TableCell>
                  <TableCell><code className="font-mono text-xs text-muted-foreground">{k.keyPrefix}…</code></TableCell>
                  <TableCell>
                    <Badge variant={k.status === 1 ? "success" : "destructive"}>
                      {k.status === 1 ? t.common.enabled : t.common.disabled}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-xs text-muted-foreground">
                    {k.lastUsedAt ? k.lastUsedAt.replace("T", " ").slice(0, 16) : t.console.never}
                  </TableCell>
                  <TableCell className="text-right">
                    <Switch checked={k.status === 1} onCheckedChange={() => toggle(k)} />
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <div className="flex items-center justify-end gap-2 text-sm text-muted-foreground">
        <span>{t.common.total} {data?.total ?? 0} {t.common.items}</span>
        <Button variant="outline" size="sm" disabled={page <= 1} onClick={() => setPage(page - 1)}>{t.common.prev}</Button>
        <span>{page} / {totalPages}</span>
        <Button variant="outline" size="sm" disabled={page >= totalPages} onClick={() => setPage(page + 1)}>{t.common.next}</Button>
      </div>
    </div>
  );
}
