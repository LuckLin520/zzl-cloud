import CryptoUtils from "./crypto";

export const API_BASE = process.env.NEXT_PUBLIC_API_BASE ?? "http://localhost:888/geo";

const TOKEN_KEY = "geo_token";

export interface ApiResult<T> {
  success: boolean;
  code: number;
  msg: string;
  data: T;
}

export class ApiError extends Error {
  code: number;
  constructor(code: number, msg: string) {
    super(msg);
    this.code = code;
  }
}

export function getToken(): string | null {
  if (typeof window === "undefined") return null;
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null) {
  if (typeof window === "undefined") return;
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

export function isNotLoginError(e: unknown): boolean {
  return e instanceof ApiError && (e.code === 2002 || e.code === 2003);
}

/**
 * 统一请求封装（走网关 lin-crypto 加解密，与 sooboo 前端 http.ts 一致）：
 * - 全项目接口一律 POST；GET/HEAD 不参与加解密，直接抛错（后端无 GET 端点）；
 * - 非 GET 即使没有业务参数也加密空串携带 AES 密钥（网关需解出密钥才能加密响应）；
 * - 响应体为密文，用本次请求的 key 解密后解析 R 包装；
 * - code=0 返回 data，否则抛 ApiError。
 */
export async function api<T>(
  path: string,
  options: { method?: string; body?: unknown; params?: Record<string, string | number | undefined>; headers?: Record<string, string> } = {}
): Promise<T> {
  const method = (options.method ?? "POST").toUpperCase();
  if (method === "GET" || method === "HEAD") {
    throw new Error(`${method} 不支持加密，平台接口一律 POST`);
  }

  const token = getToken();
  const headers: Record<string, string> = { "Content-Type": "application/json", ...options.headers };
  if (token) headers["Authorization"] = `Bearer ${token}`;

  const { key, payload } = CryptoUtils.encryptPayload(JSON.stringify(options.body || ""));

  const qs = options.params
    ? "?" + new URLSearchParams(
        Object.entries(options.params).filter(([, v]) => v !== undefined).map(([k, v]) => [k, String(v)])
      ).toString()
    : "";
  const res = await fetch(`${API_BASE}${path}${qs}`, { method, headers, body: payload });

  const text = await res.text();
  let json: ApiResult<T>;
  try {
    json = JSON.parse(CryptoUtils.decryptAES(text, key)) as ApiResult<T>;
  } catch {
    // 非密文响应（网关 5xx 等），降级按明文提示
    throw new ApiError(res.status, text.slice(0, 200) || `HTTP ${res.status}`);
  }
  if (json.code !== 0) throw new ApiError(json.code, json.msg || `HTTP ${res.status}`);
  return json.data;
}
