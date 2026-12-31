import type { Metadata } from "next";
import "./globals.css";
import { Providers } from "@/components/providers";
import { Navbar } from "@/components/navbar";
import { Footer } from "@/components/footer";

export const metadata: Metadata = {
  title: {
    default: "SooBoo GeoApi 开放平台 — IP 归属地与全球行政区划 API",
    template: "%s · SooBoo GeoApi",
  },
  description:
    "每日更新的 IP 归属地与全球行政区划开放 API：19 种语言多语言数据，按次计费，注册即送体验金。",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="zh-CN" suppressHydrationWarning>
      <body className="flex min-h-screen flex-col">
        <Providers>
          <Navbar />
          {children}
          <Footer />
        </Providers>
      </body>
    </html>
  );
}
