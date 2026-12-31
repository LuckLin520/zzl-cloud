"use client";

import Link from "next/link";
import { ArrowRight, Braces, Coins, Gauge, Languages, RefreshCw } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { useProducts, priceLabel } from "@/lib/products";
import { API_BASE } from "@/lib/api";
import { codeExamples } from "@/lib/code-examples";
import { CodeTabs } from "@/components/code-tabs";
import { GlobeCanvas } from "@/components/globe-canvas";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { CopyButton } from "@/components/copy-button";

export default function HomePage() {
  const { t, locale } = useI18n();
  const { products } = useProducts();

  const features = [
    { icon: RefreshCw, title: t.home.feature1Title, desc: t.home.feature1Desc },
    { icon: Languages, title: t.home.feature2Title, desc: t.home.feature2Desc },
    { icon: Gauge, title: t.home.feature3Title, desc: t.home.feature3Desc },
    { icon: Coins, title: t.home.feature4Title, desc: t.home.feature4Desc },
  ];

  return (
    <main className="flex-1">
      {/* Hero */}
      <section className="relative overflow-hidden">
        <GlobeCanvas className="pointer-events-none absolute left-1/2 top-[-2rem] size-[40rem] -translate-x-1/2 opacity-50 [mask-image:linear-gradient(to_bottom,black_55%,transparent_92%)] sm:top-[-3rem] sm:size-[46rem] dark:opacity-60" />
        <div className="dot-grid pointer-events-none absolute inset-0 text-primary/15" />
        <div className="pointer-events-none absolute -top-24 left-1/2 h-72 w-[42rem] -translate-x-1/2 rounded-full bg-primary/15 blur-3xl" />
        <div className="relative mx-auto max-w-6xl px-4 pb-20 pt-20 text-center sm:pt-28">
          <Badge variant="secondary" className="mx-auto mb-6">
            {t.home.badge}
          </Badge>
          <h1 className="mx-auto max-w-3xl text-4xl font-bold tracking-tight sm:text-6xl">
            {t.home.title1}
            <br />
            <span className="bg-gradient-to-r from-teal-500 via-emerald-500 to-cyan-500 bg-clip-text text-transparent">
              {t.home.title2}
            </span>
          </h1>
          <p className="mx-auto mt-6 max-w-2xl text-balance text-muted-foreground sm:text-lg">
            {t.home.subtitle}
          </p>
          <div className="mt-8 flex items-center justify-center gap-3">
            <Button asChild size="lg">
              <Link href="/register">
                {t.home.ctaStart} <ArrowRight className="size-4" />
              </Link>
            </Button>
            <Button asChild size="lg" variant="outline">
              <Link href="/pricing">{t.home.ctaPricing}</Link>
            </Button>
          </div>

          {/* 快速接入（与文档页接入示例一致） */}
          <div className="mx-auto mt-14 max-w-2xl text-left">
            <div className="mb-2 flex items-center gap-2 text-sm font-medium text-muted-foreground">
              <Braces className="size-4" /> {t.home.codeTitle}
            </div>
            <CodeTabs snippets={codeExamples(API_BASE)} className="shadow-lg shadow-primary/5" />
          </div>
        </div>
      </section>

      {/* Features */}
      <section className="mx-auto max-w-6xl px-4 py-16">
        <h2 className="text-center text-3xl font-bold">{t.home.featuresTitle}</h2>
        <div className="mt-10 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {features.map((f) => (
            <Card key={f.title} className="border/60 transition-shadow hover:shadow-md">
              <CardHeader>
                <div className="mb-2 flex size-10 items-center justify-center rounded-lg bg-primary/10 text-primary">
                  <f.icon className="size-5" />
                </div>
                <CardTitle className="text-base">{f.title}</CardTitle>
                <CardDescription>{f.desc}</CardDescription>
              </CardHeader>
            </Card>
          ))}
        </div>
      </section>

      {/* API showcase */}
      <section className="border-t bg-muted/30">
        <div className="mx-auto max-w-6xl px-4 py-16">
          <h2 className="text-center text-3xl font-bold">{t.home.apiShowcase}</h2>
          <div className="mt-10 grid gap-3 sm:grid-cols-2">
            {products.map((p) => (
              <Link key={p.code} href={`/docs?api=${p.code}`} className="group block">
                <Card className="flex items-center gap-4 p-4 transition-all group-hover:border-primary/40 group-hover:shadow-md">
                  <div className="flex-1">
                    <div className="flex items-center gap-2">
                      <Badge variant="outline" className="font-mono text-[10px] text-primary">GET</Badge>
                      <span className="font-mono text-sm text-muted-foreground">{p.path}</span>
                    </div>
                    <div className="mt-1.5 font-medium">{locale === "zh" ? p.nameZh : p.nameEn}</div>
                  </div>
                  <div className="flex items-center gap-2 text-right">
                    <div>
                      <span className="text-lg font-semibold text-primary">¥{priceLabel(p.price)}</span>
                      <span className="text-xs text-muted-foreground">{t.common.perCall}</span>
                    </div>
                    <ArrowRight className="size-4 text-muted-foreground transition-all group-hover:translate-x-0.5 group-hover:text-primary" />
                  </div>
                </Card>
              </Link>
            ))}
          </div>
          <div className="mt-8 text-center">
            <Button asChild variant="outline">
              <Link href="/pricing">{t.nav.pricing} <ArrowRight className="size-4" /></Link>
            </Button>
          </div>
        </div>
      </section>

      {/* CTA */}
      <section className="mx-auto max-w-6xl px-4 py-20 text-center">
        <h2 className="text-3xl font-bold">{t.home.ctaStart}</h2>
        <p className="mt-3 text-muted-foreground">{t.pricing.faq3A}</p>
        <Button asChild size="lg" className="mt-6">
          <Link href="/register">{t.common.register} <ArrowRight className="size-4" /></Link>
        </Button>
      </section>
    </main>
  );
}
