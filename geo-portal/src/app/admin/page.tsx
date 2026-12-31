"use client";

import { useEffect, useState } from "react";
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { useI18n } from "@/lib/i18n";
import { api } from "@/lib/api";
import { StatCard } from "@/components/stat-card";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";

interface AdminOverview {
  userCount: string | number;
  keyCount: string | number;
  todayCalls: string | number;
  todayCost: number;
  totalCost: number;
  totalRecharge: number;
}

interface DailyStat {
  day: string;
  calls: string | number;
  cost: number;
}

export default function AdminOverviewPage() {
  const { t } = useI18n();
  const [ov, setOv] = useState<AdminOverview | null>(null);
  const [daily, setDaily] = useState<DailyStat[]>([]);

  useEffect(() => {
    api<AdminOverview>("/portal/admin/overview").then(setOv).catch(() => {});
    api<DailyStat[]>("/portal/admin/stats/daily?days=30").then(setDaily).catch(() => {});
  }, []);

  const chartData = daily.map((d) => ({ day: d.day.slice(5), calls: Number(d.calls), cost: Number(d.cost) }));

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">{t.admin.overview}</h1>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {ov ? (
          <>
            <StatCard title={t.admin.userCount} value={Number(ov.userCount)} />
            <StatCard title={t.admin.keyTotal} value={Number(ov.keyCount)} />
            <StatCard title={t.admin.revenue} value={`¥${Number(ov.totalCost)}`} hint={`+¥${Number(ov.todayCost)} today`} />
            <StatCard title={t.admin.recharge} value={`¥${Number(ov.totalRecharge)}`} />
          </>
        ) : (
          Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-28" />)
        )}
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{t.console.dailyTitle}</CardTitle>
        </CardHeader>
        <CardContent className="h-72">
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart data={chartData} margin={{ left: -20, right: 8, top: 8 }}>
              <defs>
                <linearGradient id="ac" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#14b8a6" stopOpacity={0.35} />
                  <stop offset="100%" stopColor="#14b8a6" stopOpacity={0} />
                </linearGradient>
              </defs>
              <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" />
              <XAxis dataKey="day" fontSize={11} tickLine={false} axisLine={false} />
              <YAxis fontSize={11} tickLine={false} axisLine={false} allowDecimals={false} />
              <Tooltip
                contentStyle={{ background: "var(--card)", border: "1px solid var(--border)", borderRadius: 8, fontSize: 12 }}
              />
              <Area type="monotone" dataKey="calls" stroke="#14b8a6" fill="url(#ac)" strokeWidth={2} name={t.console.calls} />
            </AreaChart>
          </ResponsiveContainer>
        </CardContent>
      </Card>
    </div>
  );
}
