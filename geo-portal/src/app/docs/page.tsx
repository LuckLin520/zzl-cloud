"use client";

import { Suspense, useEffect, useState } from "react";
import { useSearchParams } from "next/navigation";
import { KeyRound, Send, BarChart3 } from "lucide-react";
import { useI18n } from "@/lib/i18n";
import { useProducts, priceLabel, type Product } from "@/lib/products";
import { API_BASE } from "@/lib/api";
import { Card, CardContent, CardHeader, CardTitle, CardDescription } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { CopyButton } from "@/components/copy-button";
import { CodeTabs } from "@/components/code-tabs";
import { codeExamples } from "@/lib/code-examples";
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from "@/components/ui/sheet";

interface OpenApiParam {
  name: string;
  in?: string;
  description?: string;
  required?: boolean;
  example?: unknown;
  schema?: { type?: string; example?: unknown; default?: unknown };
}

interface SchemaLike {
  type?: string;
  description?: string;
  $ref?: string;
  items?: SchemaLike;
  properties?: Record<string, SchemaLike>;
}

interface OpenApiDoc {
  paths?: Record<string, { get?: { summary?: string; description?: string; parameters?: OpenApiParam[]; responses?: Record<string, { content?: Record<string, { schema?: SchemaLike }> }> } }>;
  components?: { schemas?: Record<string, SchemaLike & { properties?: Record<string, SchemaLike> }> };
}

interface RespField {
  name: string;
  type: string;
  description?: string;
  /** 嵌套层级（records[] 内的行字段为 1） */
  depth: number;
}

/** lang 参数支持的 19 种全量语言（来自 CSC csv-translations.csv.gz，按 language 列 distinct 行数 ≥15 万确认全量覆盖；en 为默认回退） */
const LANG_CODES: { code: string; zh: string; en: string }[] = [
  { code: "ar", zh: "阿拉伯语", en: "Arabic" },
  { code: "br", zh: "布列塔尼语", en: "Breton" },
  { code: "de", zh: "德语", en: "German" },
  { code: "es", zh: "西班牙语", en: "Spanish" },
  { code: "fa", zh: "波斯语", en: "Persian" },
  { code: "fr", zh: "法语", en: "French" },
  { code: "hi", zh: "印地语", en: "Hindi" },
  { code: "hr", zh: "克罗地亚语", en: "Croatian" },
  { code: "it", zh: "意大利语", en: "Italian" },
  { code: "ja", zh: "日语", en: "Japanese" },
  { code: "ko", zh: "韩语", en: "Korean" },
  { code: "nl", zh: "荷兰语", en: "Dutch" },
  { code: "pl", zh: "波兰语", en: "Polish" },
  { code: "pt", zh: "葡萄牙语", en: "Portuguese" },
  { code: "pt-BR", zh: "巴西葡萄牙语", en: "Brazilian Portuguese" },
  { code: "ru", zh: "俄语", en: "Russian" },
  { code: "tr", zh: "土耳其语", en: "Turkish" },
  { code: "uk", zh: "乌克兰语", en: "Ukrainian" },
  { code: "zh-CN", zh: "简体中文", en: "Simplified Chinese" },
];

function refName(ref: string): string {
  return ref.split("/").pop() ?? "object";
}

/** 字段类型展示：$ref 解析为模式名，数组递归为 T[] */
function typeName(schema: SchemaLike | undefined, components: Record<string, SchemaLike>): string {
  if (!schema) return "object";
  if (schema.$ref) return refName(schema.$ref);
  if (schema.type === "array") return `${typeName(schema.items, components)}[]`;
  return schema.type ?? "object";
}

/** 递归展开对象/对象数组的字段（如 PageVO.records → StateVO 的行字段），visited 防自引用环 */
function collectFields(
  schemaName: string,
  components: Record<string, SchemaLike>,
  depth: number,
  visited: Set<string>,
  out: RespField[]
) {
  const MAX_NEST = 1;
  if (depth > MAX_NEST || visited.has(schemaName)) return;
  visited.add(schemaName);
  const props = components[schemaName]?.properties ?? {};
  for (const [name, p] of Object.entries(props)) {
    out.push({ name, type: typeName(p, components), description: p.description, depth });
    const nestedRef = p.$ref ?? (p.type === "array" ? p.items?.$ref : undefined);
    if (nestedRef) collectFields(refName(nestedRef), components, depth + 1, new Set(visited), out);
  }
}

/** 从 OpenAPI 解析响应 data 字段（成功响应 200 → R 包装 → data.$ref，嵌套对象/数组递归展开） */
function responseFields(doc: OpenApiDoc | null, path: string): RespField[] {
  const components = doc?.components?.schemas ?? {};
  const op = doc?.paths?.[path]?.get;
  const ref = op?.responses?.["200"]?.content?.["*/*"]?.schema?.$ref;
  if (!ref) return [];
  const wrapper = components[refName(ref)];
  const dataRef = wrapper?.properties?.data?.$ref;
  if (!dataRef) return [];
  const out: RespField[] = [];
  collectFields(refName(dataRef), components, 0, new Set(), out);
  return out;
}

/** 抽屉内的接口详情：请求参数 + 响应字段（数据来自后端 /v3/api-docs，与代码定义实时同步） */
function ApiDetailContent({ product, doc }: { product: Product; doc: OpenApiDoc | null }) {
  const { t } = useI18n();
  const op = doc?.paths?.[product.path]?.get;
  const params = (op?.parameters ?? []).filter((p) => p.in === undefined || p.in === "query");
  const respFields = responseFields(doc, product.path);

  return (
    <div className="min-h-0 flex-1 overflow-y-auto">
      {/* 请求参数 */}
      <div className="sticky top-0 z-10 border-b bg-muted px-5 py-2 text-sm font-medium text-muted-foreground">
        {t.docs.param}
      </div>
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead className="w-32">{t.docs.param}</TableHead>
            <TableHead className="w-24">{t.docs.type}</TableHead>
            <TableHead className="w-20">{t.docs.required}</TableHead>
            <TableHead>{t.pricing.description}</TableHead>
            <TableHead className="w-36">{t.docs.example}</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {params.length === 0 ? (
            <TableRow>
              <TableCell colSpan={5} className="h-14 text-center text-muted-foreground">{t.docs.noParams}</TableCell>
            </TableRow>
          ) : (
            params.map((p) => (
              <TableRow key={p.name}>
                <TableCell><code className="font-mono text-xs text-primary">{p.name}</code></TableCell>
                <TableCell className="font-mono text-xs text-muted-foreground">{p.schema?.type ?? "string"}</TableCell>
                <TableCell>
                  {p.required ? <span className="text-destructive text-xs">{t.docs.yes}</span> : <span className="text-muted-foreground text-xs">{t.docs.no}</span>}
                </TableCell>
                <TableCell className="whitespace-normal text-xs">
                  {p.description ?? "—"}
                  {p.name === "lang" && (
                    <span className="mt-1 block text-muted-foreground">
                      {t.docs.langHint}：{LANG_CODES.map((l) => l.code).join(" / ")}
                    </span>
                  )}
                </TableCell>
                <TableCell>
                  {(() => {
                    const ex = p.example ?? p.schema?.example ?? p.schema?.default;
                    return ex !== undefined && ex !== null ? <code className="font-mono text-xs text-muted-foreground">{String(ex)}</code> : "—";
                  })()}
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>

      {/* 响应 data 字段 */}
      <div className="sticky top-0 z-10 border-b border-t bg-muted px-5 py-2 text-sm font-medium text-muted-foreground">
        {t.docs.responseTitle}
      </div>
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead className="w-56">{t.docs.param}</TableHead>
            <TableHead className="w-32">{t.docs.type}</TableHead>
            <TableHead>{t.pricing.description}</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {respFields.length === 0 ? (
            <TableRow>
              <TableCell colSpan={3} className="h-14 text-center text-muted-foreground">—</TableCell>
            </TableRow>
          ) : (
            respFields.map((f) => (
              <TableRow key={`${f.depth}-${f.name}`} className={f.depth > 0 ? "bg-muted/30" : undefined}>
                <TableCell>
                  <code className="font-mono text-xs text-primary" style={{ paddingLeft: f.depth * 16 }}>
                    {f.depth > 0 && <span className="mr-1 text-muted-foreground">└</span>}
                    {f.name}
                  </code>
                </TableCell>
                <TableCell className="font-mono text-xs text-muted-foreground">{f.type}</TableCell>
                <TableCell className="whitespace-normal text-xs">{f.description ?? "—"}</TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
    </div>
  );
}

export default function DocsPage() {
  // useSearchParams 需要 Suspense 边界（Next 静态预渲染要求）
  return (
    <Suspense>
      <DocsPageInner />
    </Suspense>
  );
}

function DocsPageInner() {
  const { t, locale } = useI18n();
  const { products } = useProducts();
  const snippets = codeExamples(API_BASE);
  const searchParams = useSearchParams();
  const [doc, setDoc] = useState<OpenApiDoc | null>(null);
  const [active, setActive] = useState<Product | null>(null);

  // 支持外部直达：/docs?api=<code>（如首页 API 一览点击）自动打开对应详情抽屉
  useEffect(() => {
    const code = searchParams.get("api");
    if (!code || products.length === 0) return;
    const p = products.find((x) => x.code === code);
    if (p) setActive(p);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchParams, products]);

  useEffect(() => {
    // 门户永远优先取公开接口组（open）；后续候选仅作兼容回退——prod 由守卫拦截器保证全量文档任何端点都 404
    const candidates = ["/v3/api-docs/open", "/v3/api-docs/default", "/v3/api-docs"];
    (async () => {
      for (const path of candidates) {
        try {
          const res = await fetch(`${API_BASE}${path}`);
          if (!res.ok) continue;
          const json = (await res.json()) as OpenApiDoc;
          if (json?.paths && Object.keys(json.paths).length > 0) {
            setDoc(json);
            return;
          }
        } catch {
          // 尝试下一个候选
        }
      }
      setDoc(null);
    })();
  }, []);

  return (
    <main className="flex-1">
      <div className="dot-grid text-primary/15 relative border-b">
        <div className="relative mx-auto max-w-6xl px-4 py-16 text-center">
          <h1 className="text-4xl font-bold">{t.docs.title}</h1>
          <p className="mx-auto mt-3 max-w-xl text-muted-foreground">{t.docs.subtitle}</p>
        </div>
      </div>

      <div className="mx-auto max-w-6xl px-4 py-12">
        <div className="grid gap-4 md:grid-cols-3">
          {[
            { icon: KeyRound, title: t.docs.step1, desc: t.docs.step1Desc },
            { icon: Send, title: t.docs.step2, desc: t.docs.step2Desc },
            { icon: BarChart3, title: t.docs.step3, desc: t.docs.step3Desc },
          ].map((s) => (
            <Card key={s.title}>
              <CardHeader>
                <div className="mb-2 flex size-10 items-center justify-center rounded-lg bg-primary/10 text-primary">
                  <s.icon className="size-5" />
                </div>
                <CardTitle className="text-base">{s.title}</CardTitle>
                <CardDescription>{s.desc}</CardDescription>
              </CardHeader>
            </Card>
          ))}
        </div>

        <h2 className="mt-14 text-2xl font-bold">{t.docs.endpointsTitle}</h2>
        <p className="mt-1 text-sm text-muted-foreground">{t.docs.detailsDesc}</p>
        <Card className="mt-4">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t.pricing.endpoint}</TableHead>
                <TableHead>{t.pricing.product}</TableHead>
                <TableHead className="text-right">{t.pricing.price}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {products.map((p) => (
                <TableRow key={p.code} className="cursor-pointer" onClick={() => setActive(p)}>
                  <TableCell>
                    <Badge variant="outline" className="font-mono text-[10px] text-primary">{p.method}</Badge>
                    <span className="ml-2 font-mono text-xs text-primary">{p.path}</span>
                  </TableCell>
                  <TableCell>{locale === "zh" ? p.nameZh : p.nameEn}</TableCell>
                  <TableCell className="text-right">¥{priceLabel(p.price)}{t.common.perCall}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Card>

        <h2 className="mt-14 text-2xl font-bold">{t.docs.langTitle}</h2>
        <Card className="mt-4">
          <CardContent className="space-y-3 pt-6 text-sm text-muted-foreground">
            <p>{t.docs.langDesc}</p>
            <p>{t.docs.langCoverage}</p>
            <div className="flex flex-wrap gap-1.5">
              {LANG_CODES.map((l) => (
                <code key={l.code} className="rounded bg-muted px-2 py-0.5 font-mono text-xs text-primary">
                  {l.code} · {locale === "zh" ? l.zh : l.en}
                </code>
              ))}
            </div>
            <p>{t.docs.langFallback}</p>
          </CardContent>
        </Card>

        <h2 className="mt-14 text-2xl font-bold">{t.docs.examplesTitle}</h2>
        <CodeTabs snippets={snippets} className="mt-4" />

        <h2 className="mt-14 text-2xl font-bold">{t.docs.errorTitle}</h2>
        <Card className="mt-4">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead className="w-24">{t.docs.errCode}</TableHead>
                <TableHead className="w-64">{t.docs.errMeaning}</TableHead>
                <TableHead>{t.docs.errScenarios}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {[
                ["0", t.docs.e0, "—"],
                ["1", t.docs.e1, t.docs.e1Scenarios],
                ["2100", t.docs.e2100, "—"],
                ["2101", t.docs.e2101, "—"],
                ["2102", t.docs.e2102, "—"],
                ["2103", t.docs.e2103, "—"],
                ["2104", t.docs.e2104, "—"],
                ["2105", t.docs.e2105, "—"],
              ].map(([code, meaning, scenarios]) => (
                <TableRow key={code}>
                  <TableCell><code className="font-mono">{code}</code></TableCell>
                  <TableCell className="whitespace-normal">{meaning}</TableCell>
                  <TableCell className="whitespace-normal text-xs text-muted-foreground">{scenarios}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Card>
      </div>

      {/* 接口详情抽屉 */}
      <Sheet open={active !== null} onOpenChange={(v) => !v && setActive(null)}>
        <SheetContent>
          {active && (
            <>
              <SheetHeader>
                <SheetTitle className="flex flex-wrap items-center gap-2">
                  <Badge variant="outline" className="font-mono text-[10px] text-primary">{active.method}</Badge>
                  <span className="font-mono text-sm">{active.path}</span>
                </SheetTitle>
                <SheetDescription>
                  {doc?.paths?.[active.path]?.get?.summary ?? (locale === "zh" ? active.nameZh : active.nameEn)}
                  {" · "}
                  <span className="font-semibold text-primary">¥{priceLabel(active.price)}{t.common.perCall}</span>
                </SheetDescription>
                {doc?.paths?.[active.path]?.get?.description && (
                  <SheetDescription className="whitespace-normal">
                    {doc.paths[active.path].get?.description}
                  </SheetDescription>
                )}
              </SheetHeader>
              <ApiDetailContent product={active} doc={doc} />
            </>
          )}
        </SheetContent>
      </Sheet>
    </main>
  );
}
