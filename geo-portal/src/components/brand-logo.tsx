import { cn } from "@/lib/utils";

/** 品牌 Logo：圆点地球经纬意象 */
export function BrandLogo({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 32 32" fill="none" className={cn("text-primary", className)} aria-hidden>
      <circle cx="16" cy="16" r="13" stroke="currentColor" strokeWidth="2.5" />
      <ellipse cx="16" cy="16" rx="6" ry="13" stroke="currentColor" strokeWidth="2" opacity="0.55" />
      <path d="M3.5 16h25" stroke="currentColor" strokeWidth="2" opacity="0.55" />
      <circle cx="16" cy="16" r="2.5" fill="currentColor" />
    </svg>
  );
}
