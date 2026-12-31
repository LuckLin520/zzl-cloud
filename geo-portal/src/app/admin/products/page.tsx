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

interface Product {
  id: string;
  code: string;
  method: string;
  path: string;
  nameZh: string;
  nameEn: string;
  price: number;
  enabled: number;
  sort: number;
}

export default function AdminProductsPage() {
  const { t } = useI18n();
  const [products, setProducts] = useState<Product[]>([]);
  const [prices, setPrices] = useState<Record<string, string>>({});

  async function load() {
    const list = await api<Product[]>("/portal/admin/products").catch(() => []);
    setProducts(list.sort((a, b) => a.sort - b.sort));
    setPrices(Object.fromEntries(list.map((p) => [p.id, String(p.price)])));
  }

  useEffect(() => {
    load();
  }, []);

  async function savePrice(p: Product) {
    const value = prices[p.id];
    if (value === undefined || value === "") return;
    const price = Number(value);
    if (Number.isNaN(price) || price < 0) {
      toast.error("invalid price");
      return;
    }
    if (price === p.price) return;
    await api(`/portal/admin/products/${p.id}`, { method: "PUT", body: { price } });
    toast.success(`${p.code}: ¥${p.price} → ¥${price}`);
    load();
  }

  async function toggle(p: Product) {
    await api(`/portal/admin/products/${p.id}`, { method: "PUT", body: { enabled: p.enabled === 1 ? 0 : 1 } });
    load();
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">{t.admin.products}</h1>
        <p className="mt-1 text-sm text-muted-foreground">{t.pricing.subtitle}</p>
      </div>

      <Card>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t.pricing.product}</TableHead>
                <TableHead>{t.pricing.endpoint}</TableHead>
                <TableHead className="w-40">{t.admin.price}</TableHead>
                <TableHead>{t.common.status}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {products.map((p) => (
                <TableRow key={p.id}>
                  <TableCell>
                    <div className="font-medium">{p.nameZh}</div>
                    <div className="text-xs text-muted-foreground">{p.nameEn}</div>
                  </TableCell>
                  <TableCell>
                    <Badge variant="outline" className="font-mono text-[10px] text-primary">{p.method}</Badge>
                    <span className="ml-2 font-mono text-xs text-muted-foreground">{p.path}</span>
                  </TableCell>
                  <TableCell>
                    <div className="flex items-center gap-1.5">
                      <Input
                        className="h-8 w-24 text-right font-mono"
                        value={prices[p.id] ?? ""}
                        onChange={(e) => setPrices({ ...prices, [p.id]: e.target.value })}
                        onBlur={() => savePrice(p)}
                        onKeyDown={(e) => e.key === "Enter" && (e.target as HTMLInputElement).blur()}
                      />
                      <span className="text-xs text-muted-foreground">{t.common.perCall}</span>
                    </div>
                  </TableCell>
                  <TableCell>
                    <div className="flex items-center gap-2">
                      <Switch checked={p.enabled === 1} onCheckedChange={() => toggle(p)} />
                      <span className="text-xs text-muted-foreground">{p.enabled === 1 ? t.admin.listed : t.admin.unlisted}</span>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
      <p className="text-xs text-muted-foreground">※ 改价即时生效（服务端内存缓存同步刷新）</p>
    </div>
  );
}
