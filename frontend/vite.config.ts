import { defineConfig } from "vite";
import { fileURLToPath, URL } from "node:url";
import vue from "@vitejs/plugin-vue";
import AutoImport from "unplugin-auto-import/vite";
import Components from "unplugin-vue-components/vite";
import { ElementPlusResolver } from "unplugin-vue-components/resolvers";

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    AutoImport({
      resolvers: [ElementPlusResolver()],
      imports: ["vue", "vue-router", "pinia"],
      dts: "src/auto-imports.d.ts",
    }),
    Components({
      resolvers: [ElementPlusResolver()],
      dts: "src/components.d.ts",
    }),
  ],
  // 替代旧版 main.ts 中 window.global = globalThis 的全局污染 hack
  // 某些依赖（如 SockJS）在浏览器环境引用 Node 的 global，此处定义为 globalThis
  define: {
    global: "globalThis",
  },
  server: {
    port: 3000,
    proxy: {
      "/api": {
        target: "http://localhost:8080",
        changeOrigin: true,
      },
      "/ws": {
        target: "ws://localhost:8080",
        ws: true,
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: "dist",
    assetsDir: "assets",
    sourcemap: false,
    // 面向现代浏览器，减少语法降级产生的冗余 helper 代码
    target: "es2022",
    // 关闭构建时的 gzip 体积报告，加快构建速度（不影响产物体积）
    reportCompressedSize: false,
    rollupOptions: {
      output: {
        chunkFileNames: "assets/js/[name]-[hash].js",
        entryFileNames: "assets/js/[name]-[hash].js",
        assetFileNames: "assets/[ext]/[name]-[hash].[ext]",
        // Vite 8 (Rolldown) 厂商分包：将稳定的第三方依赖拆为独立 chunk，
        // 消除跨路由重复拆分并提升浏览器长期缓存命中率（manualChunks 在 Rolldown 中已废弃）
        advancedChunks: {
          groups: [
            {
              name: "vendor-element-plus",
              test: /[\\/]node_modules[\\/](element-plus|@element-plus)[\\/]/,
            },
            {
              name: "vendor-vue",
              test: /[\\/]node_modules[\\/](vue-router|pinia|@vue|vue)[\\/]/,
            },
            {
              name: "vendor",
              test: /[\\/]node_modules[\\/]/,
            },
          ],
        },
      },
    },
  },
  resolve: {
    alias: {
      "@": fileURLToPath(new URL("./src", import.meta.url)),
    },
  },
});
