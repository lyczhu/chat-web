import tseslint from '@typescript-eslint/eslint-plugin'
import tsparser from '@typescript-eslint/parser'
import pluginVue from 'eslint-plugin-vue'
import vueParser from 'vue-eslint-parser'

// ESLint 10 flat config（最小配置）
// - 复用 Vue 官方推荐规则
// - 接入 @typescript-eslint 解析器与推荐规则
// - 未引入 @eslint/js 以避免新增依赖；基础 JS 规则由 Vue/TS 插件覆盖
export default [
  {
    ignores: ['dist/**', 'node_modules/**', 'src/auto-imports.d.ts', 'src/components.d.ts', '*.config.*']
  },
  // Vue 推荐规则（含 SFC 解析）
  ...pluginVue.configs['flat/recommended'],
  // .vue 文件：用 vue-eslint-parser 解析模板，<script> 内用 ts parser
  {
    files: ['**/*.vue'],
    languageOptions: {
      parser: vueParser,
      parserOptions: {
        parser: tsparser,
        ecmaVersion: 'latest',
        sourceType: 'module'
      }
    },
    plugins: {
      '@typescript-eslint': tseslint
    },
    rules: {
      ...tseslint.configs.recommended.rules
    }
  },
  // 纯 TS/JS 文件：直接用 ts parser
  {
    files: ['**/*.{ts,tsx,cts,mts,js,jsx,cjs,mjs}'],
    languageOptions: {
      parser: tsparser,
      parserOptions: {
        ecmaVersion: 'latest',
        sourceType: 'module'
      }
    },
    plugins: {
      '@typescript-eslint': tseslint
    },
    rules: {
      ...tseslint.configs.recommended.rules
    }
  },
  // 全局规则
  {
    rules: {
      'no-unused-vars': 'off',
      '@typescript-eslint/no-unused-vars': ['warn', { argsIgnorePattern: '^_', varsIgnorePattern: '^_' }],
      // 最小配置阶段降为 warn，避免阻塞 lint；any 清理留待后续专项处理
      '@typescript-eslint/no-explicit-any': 'warn',
      'vue/multi-word-component-names': 'off'
    }
  }
]
