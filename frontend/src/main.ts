import { createApp } from "vue";
import { createPinia } from "pinia";
// 保留全量样式（含 dark 主题变量），服务式组件 ElMessage/ElMessageBox 样式不丢
// 标签组件由 unplugin-vue-components 按需引入 JS，全量 CSS 注册保证样式完整
import "element-plus/dist/index.css";
import "element-plus/theme-chalk/dark/css-vars.css";
import App from "./App.vue";
import router from "./router";
import "./styles/index.scss";

const app = createApp(App);

app.use(createPinia());
app.use(router);

app.mount("#app");
