"use client";

import { useI18n } from "@/lib/i18n";
import { useProducts, priceLabel } from "@/lib/products";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";

export default function PricingPage() {
  const { t, locale } = useI18n();
  const { products, loading } = useProducts();

  const faqs = [
    { q: t.pricing.faq1Q, a: t.pricing.faq1A },
    { q: t.pricing.faq2Q, a: t.pricing.faq2A },
    { q: t.pricing.faq3Q, a: t.pricing.faq3A },
  ];

  return (
    <main className="flex-1">
      <div className="dot-grid text-primary/15 relative border-b">
        <div className="relative mx-auto max-w-6xl px-4 py-16 text-center">
          <h1 className="text-4xl font-bold">{t.pricing.title}</h1>
          <p className="mx-auto mt-3 max-w-xl text-muted-foreground">{t.pricing.subtitle}</p>
        </div>
      </div>

      <div className="mx-auto max-w-6xl px-4 py-12">
        <Card>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t.pricing.product}</TableHead>
                <TableHead>{t.pricing.endpoint}</TableHead>
                <TableHead className="text-right">{t.pricing.price}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading && (
                <TableRow>
                  <TableCell colSpan={3} className="text-center text-muted-foreground">{t.common.loading}</TableCell>
                </TableRow>
              )}
              {products.map((p) => (
                <TableRow key={p.code}>
                  <TableCell>
                    <div className="font-medium">{locale === "zh" ? p.nameZh : p.nameEn}</div>
                    <div className="max-w-md whitespace-normal text-xs text-muted-foreground">
                      {locale === "zh" ? p.descZh : p.descEn}
                    </div>
                  </TableCell>
                  <TableCell>
                    <Badge variant="outline" className="font-mono text-[10px] text-primary">{p.method}</Badge>
                    <span className="ml-2 font-mono text-xs text-muted-foreground">{p.path}</span>
                  </TableCell>
                  <TableCell className="text-right">
                    <span className="font-semibold text-primary">¥{priceLabel(p.price)}</span>
                    <span className="text-xs text-muted-foreground">{t.common.perCall}</span>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Card>

        <h2 className="mt-14 text-2xl font-bold">{t.pricing.faqTitle}</h2>
        <div className="mt-6 grid gap-4 md:grid-cols-3">
          {faqs.map((f) => (
            <Card key={f.q}>
              <CardHeader>
                <CardTitle className="text-base">{f.q}</CardTitle>
              </CardHeader>
              <CardContent className="text-sm text-muted-foreground">{f.a}</CardContent>
            </Card>
          ))}
        </div>
      </div>
    </main>
  );
}
