"use client";

import { useEffect, useState } from "react";
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { useI18n } from "@/lib/i18n";
import { api } from "@/lib/api";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Badge } from "@/components/ui/badge";

interface DailyStat {
  day: string;
  calls: string | number;
  successCalls: string | number;
  cost: number;
}

interface ProductStat {
  productCode: string;
  calls: string | number;
  cost: number;
}

export default function ConsoleStatsPage() {
  const { t, locale } = useI18n();
  const [daily, setDaily] = useState<DailyStat[]>([]);
  const [byProduct, setByProduct] = useState<ProductStat[]>([]);
  const [products, setProducts] = useState<{ code: string; nameZh: string; nameEn: string }[]>([]);

  useEffect(() => {
    api<DailyStat[]>("/portal/stats/daily?days=30").then(setDaily).catch(() => {});
    api<ProductStat[]>("/portal/stats/products?days=30").then(setByProduct).catch(() => {});
    api<{ code: string; nameZh: string; nameEn: string }[]>("/portal/products")
      .then(setProducts)
      .catch(() => {});
  }, []);

  const nameOf = (code: string) => {
    const p = products.find((x) => x.code === code);
    return p ? (locale === "zh" ? p.nameZh : p.nameEn) : code;
  };

  const chartData = daily.map((d) => ({ day: d.day.slice(5), cost: Number(d.cost) }));

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">{t.console.stats}</h1>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t.console.dailyTitle}</CardTitle>
        </CardHeader>
        <CardContent className="h-72">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData} margin={{ left: -20, right: 8, top: 8 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" />
              <XAxis dataKey="day" fontSize={11} tickLine={false} axisLine={false} />
              <YAxis fontSize={11} tickLine={false} axisLine={false} />
              <Tooltip
                contentStyle={{ background: "var(--card)", border: "1px solid var(--border)", borderRadius: 8, fontSize: 12 }}
              />
              <Bar dataKey="cost" fill="#14b8a6" radius={[4, 4, 0, 0]} name={t.console.cost} />
            </BarChart>
          </ResponsiveContainer>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t.console.productTitle}</CardTitle>
        </CardHeader>
        <CardContent className="p-0">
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
                <TableRow>
                  <TableCell colSpan={3} className="h-20 text-center text-muted-foreground">{t.common.empty}</TableCell>
                </TableRow>
              )}
              {byProduct.map((p) => (
                <TableRow key={p.productCode}>
                  <TableCell>
                    <Badge variant="outline" className="mr-2 font-mono text-[10px] text-primary">{p.productCode}</Badge>
                    {nameOf(p.productCode)}
                  </TableCell>
                  <TableCell className="text-right tabular-nums">{Number(p.calls)}</TableCell>
                  <TableCell className="text-right tabular-nums">¥{Number(p.cost)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  );
}
