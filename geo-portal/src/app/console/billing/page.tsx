"use client";

import { useEffect, useState } from "react";
import { useI18n } from "@/lib/i18n";
import { api } from "@/lib/api";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { CheckCircle2, XCircle } from "lucide-react";

interface Tx {
  id: string;
  type: "RECHARGE" | "GIFT" | "CONSUME" | "ADJUST";
  amount: number;
  balanceAfter: number;
  remark: string | null;
  createTime: string;
}

interface CallLog {
  id: string;
  keyName: string | null;
  productCode: string | null;
  path: string;
  method: string;
  clientIp: string | null;
  success: number;
  cost: number;
  latencyMs: number | null;
  createTime: string;
}

interface Paged<T> {
  total: number;
  pageNum: number;
  pageSize: number;
  records: T[];
}

export default function ConsoleBillingPage() {
  const { t } = useI18n();
  const [tx, setTx] = useState<Paged<Tx> | null>(null);
  const [logs, setLogs] = useState<Paged<CallLog> | null>(null);
  const [txPage, setTxPage] = useState(1);
  const [logPage, setLogPage] = useState(1);
  const pageSize = 15;

  useEffect(() => {
    api<Paged<Tx>>(`/portal/transactions?pageNum=${txPage}&pageSize=${pageSize}`).then(setTx).catch(() => {});
  }, [txPage]);

  useEffect(() => {
    api<Paged<CallLog>>(`/portal/call-logs?pageNum=${logPage}&pageSize=${pageSize}`).then(setLogs).catch(() => {});
  }, [logPage]);

  function pager(p: Paged<unknown> | null, setPage: (n: number) => void) {
    if (!p) return null;
    const totalPages = Math.max(1, Math.ceil(p.total / p.pageSize));
    return (
      <div className="flex items-center justify-end gap-2 text-sm text-muted-foreground">
        <span>{t.common.total} {p.total} {t.common.items}</span>
        <Button variant="outline" size="sm" disabled={p.pageNum <= 1} onClick={() => setPage(p.pageNum - 1)}>
          {t.common.prev}
        </Button>
        <span>{p.pageNum} / {totalPages}</span>
        <Button variant="outline" size="sm" disabled={p.pageNum >= totalPages} onClick={() => setPage(p.pageNum + 1)}>
          {t.common.next}
        </Button>
      </div>
    );
  }

  const txBadge = (type: Tx["type"]) => {
    const variant = type === "CONSUME" ? "secondary" : type === "ADJUST" ? "outline" : "success";
    return <Badge variant={variant as never}>{t.console.txTypes[type]}</Badge>;
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">{t.console.billing}</h1>
      <Tabs defaultValue="tx">
        <TabsList>
          <TabsTrigger value="tx">{t.console.txTitle}</TabsTrigger>
          <TabsTrigger value="logs">{t.console.logTitle}</TabsTrigger>
        </TabsList>

        <TabsContent value="tx">
          <Card>
            <CardHeader><CardTitle className="text-base">{t.console.txTitle}</CardTitle></CardHeader>
            <CardContent className="p-0">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t.console.time}</TableHead>
                    <TableHead>{t.console.type}</TableHead>
                    <TableHead className="text-right">{t.console.amount}</TableHead>
                    <TableHead className="text-right">{t.console.balanceAfter}</TableHead>
                    <TableHead>{t.console.remark}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {tx?.records.map((r) => (
                    <TableRow key={r.id}>
                      <TableCell className="text-xs text-muted-foreground">{r.createTime?.replace("T", " ").slice(0, 19)}</TableCell>
                      <TableCell>{txBadge(r.type)}</TableCell>
                      <TableCell className={`text-right tabular-nums ${r.amount < 0 ? "text-muted-foreground" : "text-emerald-600 dark:text-emerald-400"}`}>
                        {r.amount > 0 ? "+" : ""}{r.amount}
                      </TableCell>
                      <TableCell className="text-right tabular-nums">{r.balanceAfter}</TableCell>
                      <TableCell className="max-w-56 truncate text-xs text-muted-foreground">{r.remark}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </CardContent>
          </Card>
          <div className="mt-3">{pager(tx, setTxPage)}</div>
        </TabsContent>

        <TabsContent value="logs">
          <Card>
            <CardHeader><CardTitle className="text-base">{t.console.logTitle}</CardTitle></CardHeader>
            <CardContent className="p-0">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t.console.time}</TableHead>
                    <TableHead>{t.console.product}</TableHead>
                    <TableHead>Key</TableHead>
                    <TableHead>{t.console.result}</TableHead>
                    <TableHead className="text-right">{t.console.cost}</TableHead>
                    <TableHead className="text-right">{t.console.latency}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {logs?.records.map((l) => (
                    <TableRow key={l.id}>
                      <TableCell className="text-xs text-muted-foreground">{l.createTime?.replace("T", " ").slice(0, 19)}</TableCell>
                      <TableCell>
                        <span className="font-mono text-xs">{l.path}</span>
                      </TableCell>
                      <TableCell className="text-xs text-muted-foreground">{l.keyName}</TableCell>
                      <TableCell>
                        {l.success === 1 ? (
                          <CheckCircle2 className="size-4 text-emerald-500" />
                        ) : (
                          <XCircle className="size-4 text-red-400" />
                        )}
                      </TableCell>
                      <TableCell className="text-right tabular-nums">{l.cost > 0 ? `¥${l.cost}` : "—"}</TableCell>
                      <TableCell className="text-right tabular-nums text-xs text-muted-foreground">{l.latencyMs} ms</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </CardContent>
          </Card>
          <div className="mt-3">{pager(logs, setLogPage)}</div>
        </TabsContent>
      </Tabs>
    </div>
  );
}
