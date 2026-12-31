"use client";

import { useEffect, useState } from "react";
import { api } from "@/lib/api";

export interface Product {
  id: string;
  code: string;
  method: string;
  path: string;
  nameZh: string;
  nameEn: string;
  descZh: string | null;
  descEn: string | null;
  price: number;
  enabled: number;
  sort: number;
}

export function useProducts(enabledOnly = true) {
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api<Product[]>("/portal/products")
      .then((list) => setProducts(enabledOnly ? list.filter((p) => p.enabled === 1) : list))
      .catch(() => setProducts([]))
      .finally(() => setLoading(false));
  }, [enabledOnly]);

  return { products, loading };
}

/** ¥0.005 → "0.005"；¥0.5 → "0.50" 之类的简洁展示 */
export function priceLabel(price: number): string {
  if (price === 0) return "0";
  return price.toFixed(4).replace(/(\.\d\d[1-9]?)0+$/, "$1").replace(/\.00$/, "");
}
