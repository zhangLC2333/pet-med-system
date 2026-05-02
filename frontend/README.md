# 宠物识别与诊疗前端（Vue3 + Vite）

## 1. 页面模块

- 系统总览：展示识别、病历、诊断统计
- 宠物档案：宠物信息增删改查
- 智能识别中心：
  - 图片识别
  - 视频识别
  - 摄像头识别（浏览器抓拍 / 后端本机摄像头）
  - 模型选择（支持多模型切换）
- 诊疗信息管理：病历与诊断记录管理

> 已移除药品管理模块。

## 2. 运行步骤

```bash
cd pet-med-system/frontend
npm install --cache .npm-cache
```

开发环境：

```bash
$env:NPM_CONFIG_CACHE = ".npm-cache"
npm run dev
```

生产构建：

```bash
$env:NPM_CONFIG_CACHE = ".npm-cache"
npm run build
```

## 3. 环境变量

复制模板：

```bash
cp .env.example .env
```

默认：

```env
VITE_API_BASE_URL=/api
```

若后端在 `http://127.0.0.1:8080`：

```env
VITE_API_BASE_URL=http://127.0.0.1:8080/api
```

## 4. 后端接口依赖

- `GET /health`
- `GET/POST/PUT/DELETE /pets`
- `GET /recognitions/models`
- `POST /recognitions/image`
- `POST /recognitions/video`
- `POST /recognitions/camera`
- `GET /recognitions`
- `GET/POST /medical-records`
- `GET/POST /diagnoses`
