# 戏曲文化交流平台 - 前端

Vue 3 + Vite + Element Plus 构建的单页应用。

## 技术栈

- Vue 3.5 + Composition API
- Vue Router 5
- Element Plus + ECharts 6
- Axios（JWT 认证封装见 `src/api/http.js`）

## 本地开发

```bash
npm install
npm run dev
```

默认访问 http://localhost:5173

API 代理配置在 `vite.config.js`：开发环境将 `/api` 转发至后端（默认 `http://localhost:8081`）。

## 生产构建

```bash
npm run build
```

产物输出至 `dist/`，可通过 `scripts/deploy-frontend.sh` 部署。

## 主要目录

| 路径 | 说明 |
|------|------|
| `src/views/` | 页面组件 |
| `src/components/Navigation.vue` | 全局导航 |
| `src/router/index.js` | 路由与登录守卫 |
| `src/api/http.js` | Axios 实例与 Token 管理 |
| `src/styles/theme.css` | 中国风全局主题 |

## 完整文档

详见项目根目录 [戏曲文化交流平台项目说明文档.md](../戏曲文化交流平台项目说明文档.md)。
