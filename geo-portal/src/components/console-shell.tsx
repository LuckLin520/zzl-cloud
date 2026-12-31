"use client";

import { useEffect } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { LayoutDashboard, KeyRound, BarChart3, ReceiptText, ShieldCheck, Users } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { useAuth } from "@/lib/auth";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";

/** 控制台/管理端共享外壳：登录校验 + 侧边导航（Navbar/Footer 由根布局提供） */
export function ConsoleShell({ role, children }: { role?: "ADMIN"; children: React.ReactNode }) {
  const { t } = useI18n();
  const { user, loading } = useAuth();
  const router = useRouter();
  const pathname = usePathname();

  useEffect(() => {
    if (!loading && !user) router.replace("/login");
    if (!loading && user && role === "ADMIN" && user.role !== "ADMIN") router.replace("/console");
  }, [loading, user, role, router]);

  if (loading || !user) {
    return (
      <div className="mx-auto w-full max-w-6xl flex-1 space-y-4 px-4 py-10">
        <Skeleton className="h-8 w-40" />
        <Skeleton className="h-40 w-full" />
      </div>
    );
  }

  const items = [
    { href: role === "ADMIN" ? "/admin" : "/console", label: role === "ADMIN" ? t.admin.overview : t.console.overview, icon: LayoutDashboard, exact: true },
    ...(role === "ADMIN"
      ? [
          { href: "/admin/products", label: t.admin.products, icon: ShieldCheck, exact: false },
          { href: "/admin/users", label: t.admin.users, icon: Users, exact: false },
          { href: "/admin/keys", label: t.admin.keys, icon: KeyRound, exact: false },
        ]
      : [
          { href: "/console/keys", label: t.console.keys, icon: KeyRound, exact: false },
          { href: "/console/stats", label: t.console.stats, icon: BarChart3, exact: false },
          { href: "/console/billing", label: t.console.billing, icon: ReceiptText, exact: false },
        ]),
  ];

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-1 gap-8 px-4 py-8">
        <aside className="w-44 shrink-0">
          <div className="sticky top-20 space-y-1">
            <div className="mb-3 px-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
              {role === "ADMIN" ? t.admin.title : t.console.title}
            </div>
            {items.map((item) => {
              const active = item.exact ? pathname === item.href : pathname.startsWith(item.href);
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  className={cn(
                    "flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm transition-colors hover:bg-accent hover:text-accent-foreground",
                    active && "bg-primary/10 font-medium text-primary"
                  )}
                >
                  <item.icon className="size-4" />
                  {item.label}
                </Link>
              );
            })}
          </div>
        </aside>
        <main className="min-w-0 flex-1">{children}</main>
      </div>
  );
}
