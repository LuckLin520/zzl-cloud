"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Gift } from "lucide-react";
import { toast } from "sonner";
import { useI18n } from "@/lib/i18n";
import { api } from "@/lib/api";
import { useAuth, type UserInfo } from "@/lib/auth";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { BrandLogo } from "@/components/brand-logo";

interface LoginResp {
  token: string;
  user: UserInfo;
}

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const RESEND_SECONDS = 60;

export default function RegisterPage() {
  const { t } = useI18n();
  const { signIn } = useAuth();
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [emailCode, setEmailCode] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [sending, setSending] = useState(false);
  const [resendIn, setResendIn] = useState(0);
  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);

  useEffect(
    () => () => {
      if (timerRef.current) clearInterval(timerRef.current);
    },
    [],
  );

  const emailValid = EMAIL_RE.test(email);
  const canSend = emailValid && resendIn === 0 && !sending;

  function startCooldown() {
    setResendIn(RESEND_SECONDS);
    timerRef.current = setInterval(() => {
      setResendIn((s) => {
        if (s <= 1 && timerRef.current) {
          clearInterval(timerRef.current);
          timerRef.current = null;
        }
        return Math.max(0, s - 1);
      });
    }, 1000);
  }

  async function sendCode(e: React.MouseEvent) {
    e.preventDefault();
    if (!emailValid) return;
    setSending(true);
    try {
      await api("/portal/auth/sendCode", {
        method: "POST",
        params: { email: email.trim().toLowerCase() },
      });
      toast.success(t.auth.codeSent);
      startCooldown();
    } catch (err) {
      toast.error(err instanceof Error ? err.message : String(err));
    } finally {
      setSending(false);
    }
  }

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    if (password !== confirmPassword) {
      toast.error(t.auth.passwordMismatch);
      return;
    }
    setSubmitting(true);
    try {
      const data = await api<LoginResp>("/portal/auth/register", {
        body: { email: email.trim().toLowerCase(), password, emailCode },
      });
      signIn(data.token, data.user);
      toast.success(t.auth.registerHint);
      router.push("/console/keys");
    } catch (err) {
      toast.error(err instanceof Error ? err.message : String(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="dot-grid text-primary/10 flex flex-1 items-center justify-center px-4 py-16">
      <Card className="w-full max-w-sm shadow-lg shadow-primary/5">
        <CardHeader className="items-center text-center">
          <BrandLogo className="mx-auto size-10" />
          <CardTitle className="text-xl">{t.auth.registerTitle}</CardTitle>
          <CardDescription>{t.brand}</CardDescription>
          <Badge variant="secondary" className="mt-1">
            <Gift className="size-3" /> {t.auth.registerHint}
          </Badge>
        </CardHeader>
        <CardContent>
          <form onSubmit={submit} className="space-y-4">
            <div className="space-y-1.5">
              <Label htmlFor="email">{t.common.email}</Label>
              <Input
                id="email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
                maxLength={128}
                autoComplete="email"
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="emailCode">{t.common.emailCode}</Label>
              <div className="flex gap-2">
                <Input
                  id="emailCode"
                  value={emailCode}
                  onChange={(e) =>
                    setEmailCode(e.target.value.replace(/\D/g, ""))
                  }
                  required
                  maxLength={6}
                  inputMode="numeric"
                  autoComplete="one-time-code"
                />
                <Button
                  type="button"
                  variant="outline"
                  className="shrink-0"
                  disabled={!canSend}
                  onClick={sendCode}
                >
                  {resendIn > 0
                    ? t.common.resendIn.replace("{s}", String(resendIn))
                    : t.common.sendCode}
                </Button>
              </div>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="password">{t.common.password}</Label>
              <Input
                id="password"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                minLength={6}
                maxLength={64}
                autoComplete="new-password"
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="confirmPassword">
                {t.common.confirmPassword}
              </Label>
              <Input
                id="confirmPassword"
                type="password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                required
                minLength={6}
                maxLength={64}
                autoComplete="new-password"
              />
            </div>
            <Button type="submit" className="w-full" disabled={submitting}>
              {t.auth.registerCta}
            </Button>
          </form>
          <p className="mt-4 text-center text-sm text-muted-foreground">
            <Link href="/login" className="text-primary hover:underline">
              {t.auth.toLogin}
            </Link>
          </p>
        </CardContent>
      </Card>
    </main>
  );
}
