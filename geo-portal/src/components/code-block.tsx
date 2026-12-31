"use client";

import { useMemo } from "react";

type TokenType = "comment" | "string" | "number" | "keyword" | "function" | "plain";

interface Token {
  type: TokenType;
  value: string;
}

/** 各语言关键字（仅示例片段级别，按整词匹配） */
const KEYWORDS: Record<string, Set<string>> = {
  bash: new Set(["curl", "if", "then", "else", "fi", "for", "in", "do", "done"]),
  javascript: new Set([
    "const", "let", "var", "await", "async", "function", "return", "new",
    "import", "from", "export", "default", "try", "catch", "throw",
    "if", "else", "for", "of", "in", "typeof", "class", "extends",
    "true", "false", "null", "undefined",
  ]),
  java: new Set([
    "import", "package", "public", "private", "protected", "class", "static",
    "void", "new", "return", "throws", "try", "catch", "finally",
    "if", "else", "for", "while", "true", "false", "null", "this",
    "extends", "implements", "String", "int", "long", "boolean", "Exception",
  ]),
  python: new Set([
    "import", "from", "as", "def", "return", "if", "else", "elif",
    "for", "in", "while", "with", "None", "True", "False",
    "pass", "raise", "try", "except",
  ]),
};

const LINE_COMMENT: Record<string, string[]> = {
  bash: ["#"],
  javascript: ["//"],
  java: ["//"],
  python: ["#"],
};

const BLOCK_COMMENT: Record<string, [string, string][]> = {
  javascript: [["/*", "*/"]],
  java: [["/*", "*/"]],
  bash: [],
  python: [],
};

function isWordChar(ch: string): boolean {
  return /[A-Za-z0-9_$]/.test(ch);
}

/**
 * 单遍扫描分词：先吃字符串/注释（保证 http:// 等含 // 的内容不被误判），
 * 再在代码区按整词匹配关键字与数字。其余字符合并为 plain，原样输出。
 */
function tokenize(code: string, language: string): Token[] {
  const keywords = KEYWORDS[language] ?? new Set<string>();
  const lineComments = LINE_COMMENT[language] ?? ["//", "#"];
  const blockComments = BLOCK_COMMENT[language] ?? [];
  const tokens: Token[] = [];
  let plain = "";
  const flush = () => {
    if (plain) {
      tokens.push({ type: "plain", value: plain });
      plain = "";
    }
  };

  let i = 0;
  while (i < code.length) {
    // 块注释
    const block = blockComments.find(([open]) => code.startsWith(open, i));
    if (block) {
      const end = code.indexOf(block[1], i + block[0].length);
      const stop = end === -1 ? code.length : end + block[1].length;
      flush();
      tokens.push({ type: "comment", value: code.slice(i, stop) });
      i = stop;
      continue;
    }
    // 行注释
    const line = lineComments.find((c) => code.startsWith(c, i));
    if (line) {
      const end = code.indexOf("\n", i);
      const stop = end === -1 ? code.length : end;
      flush();
      tokens.push({ type: "comment", value: code.slice(i, stop) });
      i = stop;
      continue;
    }
    // 字符串（'…' "…" `…`，支持反斜杠转义）
    const ch = code[i];
    if (ch === "'" || ch === '"' || ch === "`") {
      let j = i + 1;
      while (j < code.length) {
        if (code[j] === "\\") {
          j += 2;
          continue;
        }
        if (code[j] === ch) {
          j += 1;
          break;
        }
        // 单引号/双引号不跨行（模板字符串与 Python 三引号除外，这里示例无三引号，按简单处理）
        if ((ch === "'" || ch === '"') && code[j] === "\n") break;
        j += 1;
      }
      flush();
      tokens.push({ type: "string", value: code.slice(i, j) });
      i = j;
      continue;
    }
    // 数字（123 / 3.14 / 0xFF / 8.8.8.8 中的每段）
    if (/[0-9]/.test(ch)) {
      let j = i;
      while (j < code.length && /[0-9a-fA-FxX._]/.test(code[j])) j += 1;
      flush();
      tokens.push({ type: "number", value: code.slice(i, j) });
      i = j;
      continue;
    }
    // 单词：关键字 > 函数调用（后跟左括号）> 普通
    if (/[A-Za-z_$]/.test(ch)) {
      let j = i;
      while (j < code.length && isWordChar(code[j])) j += 1;
      const word = code.slice(i, j);
      flush();
      if (keywords.has(word)) {
        tokens.push({ type: "keyword", value: word });
      } else {
        let k = j;
        while (k < code.length && (code[k] === " " || code[k] === "\t")) k += 1;
        tokens.push({ type: code[k] === "(" ? "function" : "plain", value: word });
      }
      i = j;
      continue;
    }
    plain += ch;
    i += 1;
  }
  flush();
  return tokens;
}

/** GitHub 配色（primer light / dark）：注释灰、关键字红、字符串深蓝、数字浅蓝、函数名紫 */
const TOKEN_CLASS: Record<TokenType, string | undefined> = {
  comment: "italic text-[#59636e] dark:text-[#8b949e]",
  string: "text-[#0a3069] dark:text-[#a5d6ff]",
  number: "text-[#0550ae] dark:text-[#79c0ff]",
  keyword: "text-[#cf222e] dark:text-[#ff7b72]",
  function: "text-[#8250df] dark:text-[#d2a8ff]",
  plain: undefined,
};

/** 带语法高亮的代码块（零依赖，亮/暗主题自适应） */
export function CodeBlock({ code, language }: { code: string; language: string }) {
  const tokens = useMemo(() => tokenize(code, language), [code, language]);
  return (
    <pre className="overflow-x-auto bg-muted/60 p-4 font-mono text-[13px] leading-relaxed">
      <code className="text-[#1f2328] dark:text-[#e6edf3]">
        {tokens.map((t, idx) =>
          TOKEN_CLASS[t.type] ? (
            <span key={idx} className={TOKEN_CLASS[t.type]}>{t.value}</span>
          ) : (
            <span key={idx}>{t.value}</span>
          )
        )}
      </code>
    </pre>
  );
}
