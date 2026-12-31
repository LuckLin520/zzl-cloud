"use client";

import { useEffect, useRef } from "react";
import createGlobe, { type COBEOptions } from "cobe";
import { useTheme } from "next-themes";

/** 主题配色：深色用深青球体 + 亮青高亮，浅色用浅色球体 + 青绿高亮 */
type GlobeTheme = Pick<COBEOptions, "dark" | "diffuse" | "mapBrightness" | "baseColor" | "glowColor">;

function themeColors(dark: boolean): GlobeTheme {
  return {
    dark: dark ? 1 : 0,
    diffuse: dark ? 1.2 : 2.4,
    mapBrightness: dark ? 5.5 : 6,
    baseColor: dark ? [0.12, 0.28, 0.3] : [0.9, 0.96, 0.96],
    glowColor: dark ? [0.05, 0.18, 0.2] : [0.7, 0.92, 0.9],
  };
}

/**
 * Hero 背景地球：cobe v2（MIT，~5KB）WebGL 渲染。
 * 仅作装饰——容器配 pointer-events-none，不拦截页面交互；
 * 主题切换原地更新配色；滚出视口或系统开启"减少动效"时停止自转。
 */
export function GlobeCanvas({ className }: { className?: string }) {
  const wrapperRef = useRef<HTMLDivElement>(null);
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const globeRef = useRef<ReturnType<typeof createGlobe> | null>(null);
  const { resolvedTheme } = useTheme();
  const themeRef = useRef(resolvedTheme);

  useEffect(() => {
    themeRef.current = resolvedTheme;
  }, [resolvedTheme]);

  // 创建 + 渲染循环（仅一次；主题变化走下面的 update）
  useEffect(() => {
    const wrapper = wrapperRef.current;
    const canvas = canvasRef.current;
    if (!wrapper || !canvas) return;

    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    let width = wrapper.offsetWidth;
    let phi = 0;
    let inView = true;
    let lastSize = 0;

    const resize = new ResizeObserver(([entry]) => {
      width = entry?.contentRect.width ?? width;
    });
    resize.observe(wrapper);
    const visibility = new IntersectionObserver(([entry]) => {
      inView = entry?.isIntersecting ?? true;
    });
    visibility.observe(wrapper);

    const globe = createGlobe(canvas, {
      devicePixelRatio: dpr,
      width: width * dpr,
      height: width * dpr,
      phi: 0,
      theta: 0.22,
      mapSamples: 20000,
      markerColor: [0, 0, 0],
      ...themeColors(themeRef.current === "dark"),
    });
    globeRef.current = globe;

    let raf = 0;
    const loop = () => {
      if (inView) {
        if (!reduceMotion) phi += 0.0025;
        const size = width * dpr;
        const state: Partial<COBEOptions> = { phi };
        if (size !== lastSize) {
          state.width = size;
          state.height = size;
          lastSize = size;
        }
        globe.update(state);
      }
      raf = requestAnimationFrame(loop);
    };
    raf = requestAnimationFrame(loop);

    return () => {
      cancelAnimationFrame(raf);
      resize.disconnect();
      visibility.disconnect();
      globeRef.current = null;
      globe.destroy();
      // v2 会把 canvas 包进自建的 wrapper div，销毁后还原结构，避免重建时嵌套残留
      const inserted = canvas.parentElement;
      if (inserted && inserted !== wrapper) {
        wrapper.appendChild(canvas);
        inserted.remove();
      }
    };
  }, []);

  // 主题切换：原地更新配色，不重建（自转角度不中断）
  useEffect(() => {
    globeRef.current?.update(themeColors(resolvedTheme === "dark"));
  }, [resolvedTheme]);

  return (
    <div ref={wrapperRef} className={className} aria-hidden>
      <canvas ref={canvasRef} className="size-full" />
    </div>
  );
}
