"use client";

import Link from "next/link";
import { useI18n } from "@/lib/i18n";
import { BrandLogo } from "@/components/brand-logo";
import { CONTACT } from "@/lib/contact";

export function Footer() {
  const { t } = useI18n();
  return (
    <footer className="border-t">
      <div className="mx-auto grid max-w-6xl gap-8 px-4 py-10 sm:grid-cols-3">
        <div>
          <div className="flex items-center gap-2 font-semibold">
            <BrandLogo className="size-5" />
            {t.brandShort}
          </div>
          <p className="mt-2 text-sm text-muted-foreground">{t.brand}</p>
        </div>
        <div className="text-sm">
          <div className="mb-2 font-medium">{t.nav.docs}</div>
          <ul className="space-y-1.5 text-muted-foreground">
            <li><Link className="hover:text-primary" href="/pricing">{t.nav.pricing}</Link></li>
            <li><Link className="hover:text-primary" href="/docs">{t.nav.docs}</Link></li>
            <li><Link className="hover:text-primary" href="/console">{t.nav.console}</Link></li>
          </ul>
        </div>
        <div className="text-sm">
          <div className="mb-2 font-medium">{t.nav.contact}</div>
          <ul className="space-y-1.5 text-muted-foreground">
            <li>QQ: {CONTACT.qq}</li>
            <li>{t.contact.wechat}: {CONTACT.wechat}</li>
            <li>{t.contact.email}: {CONTACT.email}</li>
          </ul>
        </div>
      </div>
      <div className="border-t py-4 text-center text-xs text-muted-foreground">
        © {new Date().getFullYear()} {t.brandShort}
      </div>
    </footer>
  );
}
