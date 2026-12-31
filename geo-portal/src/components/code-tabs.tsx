"use client";

import { useState } from "react";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { CopyButton } from "@/components/copy-button";
import { CodeBlock } from "@/components/code-block";
import { cn } from "@/lib/utils";

/** Tab 标签 → 高亮语言（与 lib/code-examples 的示例一一对应） */
const TAB_LANGUAGE: Record<string, string> = {
  cURL: "bash",
  JavaScript: "javascript",
  Java: "java",
  Python: "python",
};

/** 多语言接入示例 Tab 卡片（首页与文档页共用，内容一致） */
export function CodeTabs({ snippets, className }: { snippets: [string, string][]; className?: string }) {
  const [lang, setLang] = useState(snippets[0][0]);
  const activeCode = snippets.find(([l]) => l === lang)?.[1] ?? snippets[0][1];

  return (
    <div className={cn("overflow-hidden rounded-xl border bg-card shadow-sm", className)}>
      <Tabs defaultValue={snippets[0][0]} onValueChange={setLang}>
        <div className="flex items-center justify-between border-b px-3 py-1.5">
          <TabsList>
            {snippets.map(([l]) => (
              <TabsTrigger key={l} value={l}>{l}</TabsTrigger>
            ))}
          </TabsList>
          <CopyButton text={activeCode} />
        </div>
        {snippets.map(([l, code]) => (
          <TabsContent key={l} value={l} className="mt-0">
            <CodeBlock code={code} language={TAB_LANGUAGE[l] ?? "bash"} />
          </TabsContent>
        ))}
      </Tabs>
    </div>
  );
}
