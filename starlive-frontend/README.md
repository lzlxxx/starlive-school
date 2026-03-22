# StarLive 前端项目

基于 Vue 3 + Vite + Element Plus 的短视频平台前端项目

## 功能模块

### 1. 用户模块
- ✅ 手机号登录/注册
- ✅ 个人中心（查看/编辑资料）
- ✅ 上传/更换头像
- ✅ 修改用户名
- ✅ 查看个人作品
- ✅ 关注/粉丝管理

### 2. 短视频模块
- ✅ 视频流浏览（瀑布流）
- ✅ 视频详情页
- ✅ 视频上传（支持分片上传）
- ✅ 视频推荐
- ✅ 点赞/收藏/分享

### 3. 评论模块
- ✅ 发表评论
- ✅ 回复评论
- ✅ 评论点赞
- ✅ 查看回复列表

### 4. 收藏模块
- ✅ 创建收藏夹
- ✅ 收藏视频
- ✅ 查看收藏夹
- ✅ 管理收藏

### 5. 活动模块
- ✅ 活动列表（推荐/附近/我的）
- ✅ 活动详情
- ✅ 创建活动
- ✅ 活动搜索
- ✅ 活动视频展示

## 技术栈

- **框架**: Vue 3 (Composition API)
- **构建工具**: Vite
- **UI 组件库**: Element Plus
- **路由**: Vue Router 4
- **HTTP 客户端**: Axios
- **视频播放**: Video.js

## 项目结构

```
starlive-frontend/
├── src/
│   ├── api/              # API 接口
│   │   ├── user.js       # 用户相关接口
│   │   ├── video.js      # 视频相关接口
│   │   ├── function.js   # 公共功能接口（点赞/关注/收藏）
│   │   └── event.js      # 活动相关接口
│   ├── views/            # 页面组件
│   │   ├── Home.vue          # 首页-短视频流
│   │   ├── Discover.vue      # 发现-活动列表
│   │   ├── Upload.vue        # 上传视频
│   │   ├── Profile.vue       # 个人中心
│   │   ├── VideoDetail.vue   # 视频详情
│   │   ├── EventDetail.vue   # 活动详情
│   │   ├── UserHome.vue      # 用户主页
│   │   └── Collection.vue    # 我的收藏
│   ├── router/           # 路由配置
│   │   └── index.js
│   ├── utils/            # 工具函数
│   │   └── request.js    # Axios 封装
│   ├── App.vue           # 根组件
│   └── main.js           # 入口文件
├── index.html
├── vite.config.js        # Vite 配置
├── package.json
└── README.md
```

## 安装依赖

```bash
npm install
```

## 运行项目

```bash
npm run dev
```

项目将运行在 `http://localhost:8080`

## 构建生产版本

```bash
npm run build
```

## API 代理配置

项目已配置 API 代理，所有 `/api` 开头的请求会被代理到后端服务 `http://localhost:10080`

如需修改后端地址，请编辑 `vite.config.js` 文件：

```javascript
server: {
  proxy: {
    '/api': {
      target: 'http://localhost:10080',  // 修改为你的后端地址
      changeOrigin: true,
      rewrite: (path) => path.replace(/^\/api/, '')
    }
  }
}
```

## 页面路由

| 路径 | 页面 | 说明 |
|------|------|------|
| `/` | Home | 首页-短视频流 |
| `/discover` | Discover | 发现-活动列表 |
| `/upload` | Upload | 上传视频 |
| `/profile` | Profile | 个人中心 |
| `/video/:id` | VideoDetail | 视频详情 |
| `/event/:id` | EventDetail | 活动详情 |
| `/user/:id` | UserHome | 用户主页 |
| `/collection` | Collection | 我的收藏 |

## 注意事项

1. **登录状态**: 用户信息存储在 `localStorage` 中，key 为 `userInfo`
2. **图片/视频资源**: 需要配置 MinIO 或其他对象存储服务
3. **视频上传**: 目前为模拟上传，实际项目需要实现分片上传逻辑
4. **数据模拟**: 部分页面使用了模拟数据，需要对接实际后端 API

## 后续优化建议

1. 添加状态管理（Pinia）
2. 实现真实的视频分片上传
3. 添加视频播放器控制
4. 优化移动端适配
5. 添加骨架屏加载
6. 实现虚拟滚动优化性能
7. 添加图片懒加载
8. 实现 WebSocket 实时通知

## 开发者

StarLive Team

