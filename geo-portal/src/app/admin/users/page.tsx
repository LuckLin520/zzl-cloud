"use client";

import { useEffect, useState } from "react";
import { toast } from "sonner";
import { ChartColumn, Eye, ReceiptText, Search, Wallet } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { api } from "@/lib/api";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Card, CardContent } from "@/components/ui/card";
import { CheckCircle2, XCircle } from "lucide-react";

interface AdminUser {
  id: string;
  username: string;
  nickname: string | null;
  role: "USER" | "ADMIN";
  balance: number;
  status: number;
  keyCount: number;
  createTime: string;
}

interface Overview {
  balance: number;
  todayCalls: number;
  todayCost: number;
  totalCalls: number;
  totalCost: number;
  keyCount: number;
}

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

interface ProductStat {
  productCode: string;
  calls: string | number;
  cost: number;
}

interface Paged<T> {
  total: number;
  pageNum: number;
  pageSize: number;
  records: T[];
}

const DETAIL_PAGE_SIZE = 10;

export default function AdminUsersPage() {
  const { t } = useI18n();
  const [data, setData] = useState<Paged<AdminUser> | null>(null);
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(1);
  const [target, setTarget] = useState<AdminUser | null>(null);
  const [amount, setAmount] = useState("");
  const [remark, setRemark] = useState("");
  const [submitting, setSubmitting] = useState(false);

  // 详情弹窗状态
  const [detailUser, setDetailUser] = useState<AdminUser | null>(null);
  const [overview, setOverview] = useState<Overview | null>(null);
  const [tx, setTx] = useState<Paged<Tx> | null>(null);
  const [logs, setLogs] = useState<Paged<CallLog> | null>(null);
  const [byProduct, setByProduct] = useState<ProductStat[]>([]);
  const [txPage, setTxPage] = useState(1);
  const [logPage, setLogPage] = useState(1);
  const [detailLoading, setDetailLoading] = useState(false);

  async function load() {
    const kw = keyword.trim();
    setData(await api<Paged<AdminUser>>(`/portal/admin/users?pageNum=${page}&pageSize=15${kw ? `&keyword=${encodeURIComponent(kw)}` : ""}`).catch(() => null));
  }

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [page]);

  // 打开详情弹窗时拉取概览 + 首屏数据
  useEffect(() => {
    if (!detailUser) return;
    setTxPage(1);
    setLogPage(1);
    setOverview(null);
    setTx(null);
    setLogs(null);
    setByProduct([]);
    setDetailLoading(true);
    const id = detailUser.id;
    Promise.all([
      api<Overview>(`/portal/admin/users/${id}/overview`).then(setOverview).catch(() => {}),
      api<Paged<Tx>>(`/portal/admin/users/${id}/transactions?pageNum=1&pageSize=${DETAIL_PAGE_SIZE}`).then(setTx).catch(() => {}),
      api<Paged<CallLog>>(`/portal/admin/users/${id}/call-logs?pageNum=1&pageSize=${DETAIL_PAGE_SIZE}`).then(setLogs).catch(() => {}),
      api<ProductStat[]>(`/portal/admin/users/${id}/stats/products?days=30`).then(setByProduct).catch(() => {}),
    ]).finally(() => setDetailLoading(false));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [detailUser?.id]);

  // 详情弹窗内翻页
  useEffect(() => {
    if (!detailUser || txPage === 1) return;
    api<Paged<Tx>>(`/portal/admin/users/${detailUser.id}/transactions?pageNum=${txPage}&pageSize=${DETAIL_PAGE_SIZE}`).then(setTx).catch(() => {});
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [txPage]);

  useEffect(() => {
    if (!detailUser || logPage === 1) return;
    api<Paged<CallLog>>(`/portal/admin/users/${detailUser.id}/call-logs?pageNum=${logPage}&pageSize=${DETAIL_PAGE_SIZE}`).then(setLogs).catch(() => {});
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [logPage]);

  async function submitTopUp() {
    if (!target) return;
    const value = Number(amount);
    if (!Number.isFinite(value) || value === 0) {
      toast.error(t.admin.topupAmount);
      return;
    }
    setSubmitting(true);
    try {
      const balanceAfter = await api<number>(`/portal/admin/users/${target.id}/topup`, {
        body: { amount: value, remark: remark.trim() || "-" },
      });
      toast.success(`${t.admin.topupDone} ¥${balanceAfter}`);
      setTarget(null);
      setAmount("");
      setRemark("");
      load();
    } catch (e) {
      toast.error(e instanceof Error ? e.message : String(e));
    } finally {
      setSubmitting(false);
    }
  }

  async function toggleStatus(u: AdminUser) {
    await api(`/portal/admin/users/${u.id}/status`, { method: "PUT", body: { status: u.status === 1 ? 0 : 1 } });
    load();
  }

  const totalPages = data ? Math.max(1, Math.ceil(data.total / data.pageSize)) : 1;

  function detailPager(p: Paged<unknown> | null, setPageFn: (n: number) => void) {
    if (!p) return null;
    const total = Math.max(1, Math.ceil(p.total / p.pageSize));
    return (
      <div className="flex items-center justify-end gap-2 py-2 text-xs text-muted-foreground">
        <span>{t.common.total} {p.total} {t.common.items}</span>
        <Button variant="outline" size="sm" disabled={p.pageNum <= 1} onClick={() => setPageFn(p.pageNum - 1)}>
          {t.common.prev}
        </Button>
        <span>{p.pageNum} / {total}</span>
        <Button variant="outline" size="sm" disabled={p.pageNum >= total} onClick={() => setPageFn(p.pageNum + 1)}>
          {t.common.next}
        </Button>
      </div>
    );
  }

  const txBadge = (type: Tx["type"]) => {
    const variant = type === "CONSUME" ? "secondary" : type === "ADJUST" ? "outline" : "success";
    return <Badge variant={variant as never}>{t.console.txTypes[type]}</Badge>;
  };

  // 备注只展示 API 端点：消费流水备注存的是"商品编码 + 路径"，仅截取路径部分
  function endpointOf(remark: string | null): string {
    if (!remark) return "—";
    const i = remark.indexOf("/");
    if (i < 0) return "—";
    return remark.slice(i).split(/\s/)[0] || "—";
  }

  const stats = overview
    ? [
        { label: t.console.balance, value: `¥${overview.balance}` },
        { label: t.console.keyCount, value: String(overview.keyCount) },
        { label: t.console.todayCalls, value: String(overview.todayCalls) },
        { label: t.console.todayCost, value: `¥${overview.todayCost}` },
        { label: t.console.totalCalls, value: String(overview.totalCalls) },
        { label: t.console.totalCost, value: `¥${overview.totalCost}` },
      ]
    : [];

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold">{t.admin.users}</h1>
        <div className="flex w-64 items-center gap-2">
          <Input
            className="h-8"
            placeholder={t.common.search}
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && (setPage(1), load())}
          />
          <Button variant="outline" size="sm" onClick={() => (setPage(1), load())}>
            <Search className="size-3.5" />
          </Button>
        </div>
      </div>

      <Card>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t.common.username}</TableHead>
                <TableHead>{t.common.balance}</TableHead>
                <TableHead>Key</TableHead>
                <TableHead>{t.common.status}</TableHead>
                <TableHead>{t.console.created}</TableHead>
                <TableHead className="text-right">{t.common.actions}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {data?.records.map((u) => (
                <TableRow key={u.id}>
                  <TableCell>
                    <div className="flex items-center gap-2">
                      <span className="font-medium">{u.nickname || u.username}</span>
                      {u.role === "ADMIN" && <Badge variant="secondary">ADMIN</Badge>}
                    </div>
                    <div className="text-xs text-muted-foreground">{u.username}</div>
                  </TableCell>
                  <TableCell className="font-mono text-sm tabular-nums">¥{u.balance}</TableCell>
                  <TableCell className="tabular-nums">{u.keyCount}</TableCell>
                  <TableCell>
                    <Badge variant={u.status === 1 ? "success" : "destructive"}>
                      {u.status === 1 ? t.common.enabled : t.common.disabled}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-xs text-muted-foreground">{u.createTime?.slice(0, 10)}</TableCell>
                  <TableCell className="text-right">
                    <div className="flex items-center justify-end gap-2">
                      <Button size="sm" variant="outline" onClick={() => setDetailUser(u)}>
                        <Eye className="size-3.5" />{t.admin.detail}
                      </Button>
                      <Button size="sm" variant="outline" onClick={() => setTarget(u)}>
                        <Wallet className="size-3.5" />{t.admin.topup}
                      </Button>
                      {u.role !== "ADMIN" && (
                        <Button size="sm" variant={u.status === 1 ? "destructive" : "default"} onClick={() => toggleStatus(u)}>
                          {u.status === 1 ? t.admin.disableUser : t.admin.enableUser}
                        </Button>
                      )}
                    </div>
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

      <Dialog open={target !== null} onOpenChange={(v) => !v && setTarget(null)}>
        <DialogContent className="max-w-sm">
          <DialogHeader>
            <DialogTitle>{t.admin.topup} — {target?.username}</DialogTitle>
            <DialogDescription>
              {t.common.balance}: ¥{target?.balance}
            </DialogDescription>
          </DialogHeader>
          <div className="space-y-3">
            <div className="space-y-1.5">
              <Label>{t.admin.topupAmount}</Label>
              <Input type="number" step="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} placeholder="100 或 -10" />
            </div>
            <div className="space-y-1.5">
              <Label>{t.admin.topupRemark}</Label>
              <Input value={remark} onChange={(e) => setRemark(e.target.value)} />
            </div>
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setTarget(null)}>{t.common.cancel}</Button>
            <Button onClick={submitTopUp} disabled={submitting || !amount}>{t.common.confirm}</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* 用户消耗 / 调用详情弹窗 */}
      <Dialog open={detailUser !== null} onOpenChange={(v) => !v && setDetailUser(null)}>
        <DialogContent className="max-h-[85vh] max-w-3xl overflow-y-auto">
          <DialogHeader>
            <DialogTitle>{t.admin.detailTitle} — {detailUser?.nickname || detailUser?.username}</DialogTitle>
          </DialogHeader>

          {detailLoading && !overview ? (
            <div className="py-10 text-center text-sm text-muted-foreground">{t.common.loading}</div>
          ) : (
            <>
              <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
                {stats.map((s) => (
                  <div key={s.label} className="rounded-lg border bg-muted/40 px-3 py-2">
                    <div className="text-[11px] text-muted-foreground">{s.label}</div>
                    <div className="font-mono text-sm font-semibold tabular-nums">{s.value}</div>
                  </div>
                ))}
              </div>

              <Tabs defaultValue="tx">
                <TabsList>
                  <TabsTrigger value="tx"><ReceiptText className="mr-1 size-3.5" />{t.console.txTitle}</TabsTrigger>
                  <TabsTrigger value="logs"><ChartColumn className="mr-1 size-3.5" />{t.console.logTitle}</TabsTrigger>
                  <TabsTrigger value="products">{t.console.productTitle}</TabsTrigger>
                </TabsList>

                <TabsContent value="tx">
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
                      {tx && tx.records.length === 0 && (
                        <TableRow><TableCell colSpan={5} className="h-16 text-center text-muted-foreground">{t.common.empty}</TableCell></TableRow>
                      )}
                      {tx?.records.map((r) => (
                        <TableRow key={r.id}>
                          <TableCell className="text-xs text-muted-foreground">{r.createTime?.replace("T", " ").slice(0, 19)}</TableCell>
                          <TableCell>{txBadge(r.type)}</TableCell>
                          <TableCell className={`text-right tabular-nums ${r.amount < 0 ? "text-muted-foreground" : "text-emerald-600 dark:text-emerald-400"}`}>
                            {r.amount > 0 ? "+" : ""}{r.amount}
                          </TableCell>
                          <TableCell className="text-right tabular-nums">{r.balanceAfter}</TableCell>
                          <TableCell className="max-w-48 truncate font-mono text-xs text-muted-foreground">{endpointOf(r.remark)}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                  {detailPager(tx, setTxPage)}
                </TabsContent>

                <TabsContent value="logs">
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
                      {logs && logs.records.length === 0 && (
                        <TableRow><TableCell colSpan={6} className="h-16 text-center text-muted-foreground">{t.common.empty}</TableCell></TableRow>
                      )}
                      {logs?.records.map((l) => (
                        <TableRow key={l.id}>
                          <TableCell className="text-xs text-muted-foreground">{l.createTime?.replace("T", " ").slice(0, 19)}</TableCell>
                          <TableCell><span className="font-mono text-xs">{l.path}</span></TableCell>
                          <TableCell className="text-xs text-muted-foreground">{l.keyName ?? "—"}</TableCell>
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
                  {detailPager(logs, setLogPage)}
                </TabsContent>

                <TabsContent value="products">
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>{t.console.product}</TableHead>
                        <TableHead className="text-right">{t.console.calls}</TableHead>
                        <TableHead className="text-right">{t.console.cost}</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {byProduct.length === 0 && (
                        <TableRow><TableCell colSpan={3} className="h-16 text-center text-muted-foreground">{t.common.empty}</TableCell></TableRow>
                      )}
                      {byProduct.map((p) => (
                        <TableRow key={p.productCode}>
                          <TableCell><Badge variant="outline" className="font-mono text-[10px] text-primary">{p.productCode}</Badge></TableCell>
                          <TableCell className="text-right tabular-nums">{Number(p.calls)}</TableCell>
                          <TableCell className="text-right tabular-nums">¥{Number(p.cost)}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </TabsContent>
              </Tabs>
            </>
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}
