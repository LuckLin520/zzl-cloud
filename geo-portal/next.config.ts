import type { NextConfig } from "next";
import WebpackObfuscator from "webpack-obfuscator";

/**
 * 生产构建防调试/防逆向：
 * - compiler.removeConsole：SWC 编译期删除所有 console.*（含第三方库）
 * - webpack-obfuscator：仅客户端 chunk，控制流平坦化 + 字符串 base64 加密 +
 *   Unicode 编码 + selfDefending + debugProtection
 * - debugProtection 的周期性 debugger 需 debugProtectionInterval > 0 才生效（默认 0）
 * - 运行时 chunk（framework/main/webpack 等）不混淆，保证 chunk 加载与水合稳定
 */
const obfuscatorOptions = {
  unicodeEscapeSequence: true,
  stringArray: true,
  stringArrayEncoding: ["base64"],
  stringArrayThreshold: 1,
  stringArrayRotate: true,
  splitStrings: true,
  splitStringsChunkLength: 8,
  controlFlowFlattening: true,
  controlFlowFlatteningThreshold: 0.5,
  selfDefending: true,
  renameGlobals: false,
  debugProtection: true,
  debugProtectionInterval: 3000, // ms：>0 才挂周期性 debugger 检查；0 等于关闭
  disableConsoleOutput: false,
} as const;

// 不混淆的运行时/引导 chunk（multimatch 按含目录的完整文件名匹配，必须带 **/ 前缀）
const obfuscatorExcludes = [
  "**/framework-*.js",
  "**/main-*.js",
  "**/main-app-*.js",
  "**/webpack-*.js",
  "**/polyfills-*.js",
];

const nextConfig: NextConfig = {
  output: "export",
  // 允许通过 Tailscale 主机名/IP 跨源访问 dev 资源（仅 dev 生效）
  allowedDevOrigins: (process.env.NEXT_PUBLIC_ALLOWED_DEV_ORIGINS ?? "")
    .split(",")
    .map((s) => s.trim())
    .filter(Boolean),
  // 仅生产构建删 console；dev 保留以便调试
  compiler: process.env.NODE_ENV === "production" ? { removeConsole: true } : {},
  webpack: (config, { isServer, dev }) => {
    // 混淆仅用于生产构建：dev 的运行时 chunk 名无哈希（webpack.js/main.js），
    // 不匹配排除规则，混淆会破坏 HMR（__webpack_require__ is not defined）
    if (!isServer && !dev) {
      config.plugins.push(
        new WebpackObfuscator(obfuscatorOptions, obfuscatorExcludes)
      );
    }
    return config;
  },
};

export default nextConfig;
