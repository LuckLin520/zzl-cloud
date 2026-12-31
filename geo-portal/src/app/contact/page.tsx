"use client";

import { MessageCircle, Mail, MessageSquare, Info } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { CONTACT } from "@/lib/contact";
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from "@/components/ui/card";
import { CopyButton } from "@/components/copy-button";

export default function ContactPage() {
  const { t } = useI18n();

  const channels = [
    { icon: MessageCircle, label: t.contact.qq, value: CONTACT.qq },
    { icon: MessageSquare, label: t.contact.wechat, value: CONTACT.wechat },
    { icon: Mail, label: t.contact.email, value: CONTACT.email },
  ];

  return (
    <main className="flex-1">
      <div className="dot-grid text-primary/15 relative border-b">
        <div className="relative mx-auto max-w-6xl px-4 py-16 text-center">
          <h1 className="text-4xl font-bold">{t.contact.title}</h1>
          <p className="mx-auto mt-3 max-w-xl text-muted-foreground">{t.contact.subtitle}</p>
        </div>
      </div>

      <div className="mx-auto max-w-4xl px-4 py-12">
        <div className="grid gap-4 sm:grid-cols-3">
          {channels.map((c) => (
            <Card key={c.label} className="text-center transition-shadow hover:shadow-md">
              <CardHeader className="items-center">
                <div className="mx-auto mb-1 flex size-12 items-center justify-center rounded-full bg-primary/10 text-primary">
                  <c.icon className="size-6" />
                </div>
                <CardTitle className="text-sm text-muted-foreground">{c.label}</CardTitle>
              </CardHeader>
              <CardContent className="flex items-center justify-center gap-1">
                <span className="font-mono text-sm font-semibold">{c.value}</span>
                <CopyButton text={c.value} />
              </CardContent>
            </Card>
          ))}
        </div>

        <Card className="mt-8 border-primary/30 bg-primary/5">
          <CardContent className="flex items-start gap-3 p-5">
            <Info className="mt-0.5 size-5 shrink-0 text-primary" />
            <div className="text-sm">
              <p className="font-medium">{t.contact.rechargeHint}</p>
              <p className="mt-1 text-muted-foreground">{t.contact.hours}</p>
            </div>
          </CardContent>
        </Card>

        <Card className="mt-4">
          <CardHeader>
            <CardTitle className="text-base">{t.pricing.faq2Q}</CardTitle>
            <CardDescription>{t.pricing.faq2A}</CardDescription>
          </CardHeader>
        </Card>
      </div>
    </main>
  );
}
