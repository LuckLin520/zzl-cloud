"use client";

import { useEffect, useState } from "react";
import { toast } from "sonner";
import { Plus, Trash2 } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { api } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { Switch } from "@/components/ui/switch";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { CopyButton } from "@/components/copy-button";

interface ApiKey {
  id: string;
  name: string;
  keyPrefix: string;
  status: number;
  lastUsedAt: string | null;
  createTime: string;
}

export default function ConsoleKeysPage() {
  const { t } = useI18n();
  const [keys, setKeys] = useState<ApiKey[]>([]);
  const [open, setOpen] = useState(false);
  const [name, setName] = useState("");
  const [created, setCreated] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function load() {
    setKeys(await api<ApiKey[]>("/portal/keys/list").catch(() => []));
  }

  useEffect(() => {
    load();
  }, []);

  async function create() {
    if (!name.trim()) return;
    setSubmitting(true);
    try {
      const created = await api<ApiKey & { key: string }>("/portal/keys", { body: { name: name.trim() } });
      setOpen(false);
      setName("");
      setCreated(created.key);
      load();
    } catch (e) {
      toast.error(e instanceof Error ? e.message : String(e));
    } finally {
      setSubmitting(false);
    }
  }

  async function toggleStatus(k: ApiKey) {
    await api(`/portal/keys/${k.id}/status`, { method: "PUT", body: { status: k.status === 1 ? 0 : 1 } });
    load();
  }

  async function remove(k: ApiKey) {
    if (!confirm(`${t.common.delete}: ${k.name}?`)) return;
    await api(`/portal/keys/${k.id}`, { method: "DELETE" });
    toast.success(t.common.delete + " ✓");
    load();
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">{t.console.keysTitle}</h1>
          <p className="mt-1 text-sm text-muted-foreground">{t.console.keysDesc}</p>
        </div>
        <Button size="sm" onClick={() => setOpen(true)}>
          <Plus className="size-4" />{t.console.createKey}
        </Button>
      </div>

      {/* 创建成功弹窗：明文只显示这一次 */}
      <Dialog open={created !== null} onOpenChange={(v) => !v && setCreated(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{t.console.keyCreated}</DialogTitle>
            <DialogDescription />
          </DialogHeader>
          <div className="flex items-center gap-2 rounded-lg bg-muted p-3">
            <code className="flex-1 break-all font-mono text-sm text-primary">{created}</code>
            {created && <CopyButton text={created} />}
          </div>
          <DialogFooter>
            <Button onClick={() => setCreated(null)}>{t.common.confirm}</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <Card>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t.console.keyName}</TableHead>
                <TableHead>Key</TableHead>
                <TableHead>{t.common.status}</TableHead>
                <TableHead>{t.console.lastUsed}</TableHead>
                <TableHead>{t.console.created}</TableHead>
                <TableHead className="text-right">{t.common.actions}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {keys.length === 0 && (
                <TableRow>
                  <TableCell colSpan={6} className="h-24 text-center text-muted-foreground">{t.common.empty}</TableCell>
                </TableRow>
              )}
              {keys.map((k) => (
                <TableRow key={k.id}>
                  <TableCell className="font-medium">{k.name}</TableCell>
                  <TableCell><code className="font-mono text-xs text-muted-foreground">{k.keyPrefix}…</code></TableCell>
                  <TableCell>
                    <Badge variant={k.status === 1 ? "success" : "destructive"}>
                      {k.status === 1 ? t.common.enabled : t.common.disabled}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-xs text-muted-foreground">
                    {k.lastUsedAt ? k.lastUsedAt.replace("T", " ").slice(0, 16) : t.console.never}
                  </TableCell>
                  <TableCell className="text-xs text-muted-foreground">{k.createTime?.slice(0, 10)}</TableCell>
                  <TableCell className="text-right">
                    <div className="flex items-center justify-end gap-2">
                      <Switch checked={k.status === 1} onCheckedChange={() => toggleStatus(k)} />
                      <Button variant="ghost" size="icon" className="size-7 text-destructive" onClick={() => remove(k)}>
                        <Trash2 className="size-3.5" />
                      </Button>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="max-w-sm">
          <DialogHeader>
            <DialogTitle>{t.console.createKey}</DialogTitle>
            <DialogDescription>{t.console.keysDesc}</DialogDescription>
          </DialogHeader>
          <div className="space-y-1.5">
            <Label htmlFor="keyName">{t.console.keyName}</Label>
            <Input id="keyName" value={name} onChange={(e) => setName(e.target.value)} placeholder={t.console.keyNamePlaceholder} />
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setOpen(false)}>{t.common.cancel}</Button>
            <Button onClick={create} disabled={submitting || !name.trim()}>{t.common.create}</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
