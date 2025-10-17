# OAuth2 认证授权详解

## 📚 什么是 OAuth2？

### 简单理解

**OAuth2（Open Authorization 2.0）** 是一个**开放的授权标准**，用于安全地授权第三方应用访问用户资源。

**生活中的例子：**

```
场景：你想用微信登录某个购物网站

传统方式（不安全）：
你告诉购物网站你的微信账号和密码
→ 购物网站用你的账号密码登录微信
→ 购物网站可以访问你所有微信信息
→ 风险：密码泄露，权限太大

OAuth2 方式（安全）：
你点击"微信登录"
→ 跳转到微信授权页面
→ 你确认授权（只授权读取头像和昵称）
→ 微信给购物网站一个"临时通行证"（Token）
→ 购物网站用Token获取你授权的信息
→ 安全：密码不泄露，权限可控，Token可过期
```

---

## 🎯 **OAuth2 核心概念**

### 四个角色

| 角色           | 英文                 | 说明               | 在本项目中的对应                      |
| -------------- | -------------------- | ------------------ | ------------------------------------- |
| **资源所有者** | Resource Owner       | 用户本人           | 使用系统的用户                        |
| **客户端**     | Client               | 需要访问资源的应用 | 前端应用（Vue3）                      |
| **授权服务器** | Authorization Server | 负责认证和授权     | `psi-oauth2` 服务                     |
| **资源服务器** | Resource Server      | 存储资源的服务器   | `psi-gateway`、`psi-login` 等业务服务 |

### 四种授权模式

| 模式           | 英文                    | 使用场景               | 安全性     |
| -------------- | ----------------------- | ---------------------- | ---------- |
| **授权码模式** | Authorization Code      | Web 应用（推荐）       | ⭐⭐⭐⭐⭐ |
| **简化模式**   | Implicit                | 单页应用               | ⭐⭐⭐     |
| **密码模式**   | Resource Owner Password | 内部应用（本项目使用） | ⭐⭐⭐⭐   |
| **客户端模式** | Client Credentials      | 服务间调用             | ⭐⭐⭐⭐   |

---

## 🔄 **本项目中的 OAuth2 流程**

### 用户登录流程（密码模式）

```
┌────────────┐                ┌────────────┐                ┌────────────┐
│   前端     │                │  OAuth2    │                │   网关     │
│  (Vue3)    │                │  认证服务  │                │  Gateway   │
└─────┬──────┘                └─────┬──────┘                └─────┬──────┘
      │                             │                             │
      │ 1. 用户输入账号密码          │                             │
      │────────────────────────────>│                             │
      │    POST /oauth/token         │                             │
      │    username=admin            │                             │
      │    password=123456           │                             │
      │    grant_type=password       │                             │
      │                             │                             │
      │                             │ 2. 验证账号密码              │
      │                             │ 3. 查询用户信息              │
      │                             │ 4. 查询用户权限              │
      │                             │                             │
      │ 5. 返回Token                 │                             │
      │<────────────────────────────│                             │
      │    {                         │                             │
      │      "access_token": "xxx",  │                             │
      │      "refresh_token": "yyy", │                             │
      │      "expires_in": 7200      │                             │
      │    }                         │                             │
      │                             │                             │
      │ 6. 携带Token访问业务接口      │                             │
      │────────────────────────────────────────────────────────────>│
      │    GET /api/user/info        │                             │
      │    Authorization: Bearer xxx │                             │
      │                             │                             │
      │                             │  7. 网关验证Token            │
      │                             │<────────────────────────────│
      │                             │     验证签名、过期时间       │
      │                             │────────────────────────────>│
      │                             │     Token有效，返回用户信息  │
      │                             │                             │
      │                             │                             │ 8. 调用业务服务
      │                             │                             │──> 业务逻辑
      │                             │                             │
      │ 9. 返回业务数据              │                             │
      │<────────────────────────────────────────────────────────────│
      │                             │                             │
```

---

## 🔑 **Token 详解**

### Access Token（访问令牌）

**作用：** 用于访问受保护的资源

**格式：** JWT（JSON Web Token）

**示例：**

```
eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJ1c2VyX25hbWUiOiJhZG1pbiIsInNjb3BlIjpbImFsbCJdLCJleHAiOjE2OTc0NTQ0MDB9.signature
│                                      │                                                                                        │
└─── Header（头部）                     └─── Payload（负载，包含用户信息）                                                        └─── Signature（签名）
```

**JWT 结构解析：**

```json
// Header（头部）- 算法和类型
{
  "alg": "RS256",        // 签名算法：RSA SHA256
  "typ": "JWT"           // Token类型
}

// Payload（负载）- 用户信息和权限
{
  "user_name": "admin",           // 用户名
  "scope": ["all"],               // 授权范围
  "exp": 1697454400,              // 过期时间（Unix时间戳）
  "authorities": ["ROLE_ADMIN"],  // 用户权限
  "jti": "xxx-xxx-xxx",           // Token唯一标识
  "client_id": "psi-client"       // 客户端ID
}

// Signature（签名）- 防止篡改
RSA256(
  base64UrlEncode(header) + "." + base64UrlEncode(payload),
  私钥
)
```

**特点：**

- ⏰ **有效期短**：本项目设置为 2 小时（7200 秒）
- 🔒 **不可篡改**：任何修改都会导致签名验证失败
- 📦 **自包含**：包含用户信息，无需每次查询数据库
- 🚫 **无法撤销**：过期前一直有效（除非加入黑名单）

### Refresh Token（刷新令牌）

**作用：** 用于获取新的 Access Token

**特点：**

- ⏰ **有效期长**：本项目设置为 7 天（604800 秒）
- 🔄 **可重复使用**：在有效期内可多次刷新
- 🔒 **更安全**：只能用于刷新，不能访问业务资源

**刷新流程：**

```
Access Token 过期
  ↓
前端检测到 401 错误
  ↓
使用 Refresh Token 请求新 Token
  ↓
POST /oauth/token
  grant_type=refresh_token
  refresh_token=yyy
  ↓
返回新的 Access Token 和 Refresh Token
  ↓
继续访问业务接口
```

---

## 🏗️ **本项目中的 OAuth2 架构**

### 服务模块

#### 1. psi-oauth2（OAuth2 认证服务）

**端口：** 8100

**职责：**

- ✅ 用户认证（验证账号密码）
- ✅ Token 生成（JWT）
- ✅ Token 验证（签名校验）
- ✅ Token 刷新
- ✅ 用户权限管理
- ✅ 客户端管理

**核心类：**

```java
// 认证配置
com.zeroone.star.oauth2.config.Oauth2Config

// 用户服务（查询用户和权限）
com.zeroone.star.oauth2.service.impl.UserDetailsServiceImpl

// Token 端点
org.springframework.security.oauth2.provider.endpoint.TokenEndpoint
```

**配置文件：**

```yaml
# psi-oauth2/src/main/resources/application.yaml
spring:
  security:
    oauth2:
      authorization:
        jwt:
          key-store: classpath:jwt.jks # JWT签名密钥库
          key-store-password: 01star # 密钥库密码
          key-alias: oauth2-jwt # 密钥别名
          key-password: 01star # 密钥密码
      resource:
        jwt:
          key-value: | # JWT公钥（用于验证）
            -----BEGIN PUBLIC KEY-----
            MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA...
            -----END PUBLIC KEY-----
```

**数据库表：**

```sql
-- 用户表
psi_user (id, username, password, ...)

-- 角色表
psi_role (id, role_name, role_key, ...)

-- 用户角色关联表
psi_user_role (user_id, role_id)

-- 菜单权限表
psi_menu (id, menu_name, permission, ...)

-- 角色菜单关联表
psi_role_menu (role_id, menu_id)
```

---

#### 2. psi-gateway（网关服务）

**端口：** 8080

**职责：**

- ✅ Token 验证（所有请求都要验证）
- ✅ 路由转发
- ✅ 权限校验
- ✅ 限流熔断

**Token 验证流程：**

```java
// 网关过滤器
public class AuthFilter implements GlobalFilter {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 1. 从请求头获取Token
        String token = exchange.getRequest().getHeaders().getFirst("Authorization");

        // 2. 去掉 "Bearer " 前缀
        token = token.replace("Bearer ", "");

        // 3. 验证Token（使用公钥验证签名）
        boolean valid = jwtComponent.verify(token);

        if (!valid) {
            // Token无效，返回401
            return unauthorized(exchange);
        }

        // 4. Token有效，继续请求
        return chain.filter(exchange);
    }
}
```

---

#### 3. psi-login（登录服务）

**端口：** 8101

**职责：**

- ✅ 登录界面相关业务
- ✅ 验证码生成
- ✅ 调用 OAuth2 服务获取 Token
- ✅ 菜单权限查询

**登录流程：**

```java
@PostMapping("/login")
public JsonVO<LoginVO> login(@RequestBody LoginDTO loginDTO) {
    // 1. 验证验证码
    validateCaptcha(loginDTO.getCaptchaKey(), loginDTO.getCaptchaCode());

    // 2. 调用OAuth2服务获取Token
    TokenVO tokenVO = oauthService.getToken(
        loginDTO.getUsername(),
        loginDTO.getPassword()
    );

    // 3. 查询用户菜单权限
    List<MenuVO> menus = menuService.queryUserMenus(loginDTO.getUsername());

    // 4. 返回登录信息
    return JsonVO.success(LoginVO.builder()
        .token(tokenVO.getAccessToken())
        .refreshToken(tokenVO.getRefreshToken())
        .menus(menus)
        .build());
}
```

---

## 🔐 **OAuth2 密码模式详解**

### 什么是密码模式？

**Resource Owner Password Credentials Grant**（资源所有者密码凭证授权）

**特点：**

- 用户直接输入账号密码
- 适用于**内部系统**（用户信任应用）
- 本项目使用此模式

### 完整流程图

```
┌─────────────────────────────────────────────────────────────────┐
│                         1. 用户访问系统                          │
└───────────────────────────────┬─────────────────────────────────┘
                                ↓
                    ┌───────────────────────┐
                    │    显示登录页面        │
                    │  (前端 LoginView.vue)  │
                    └───────────┬───────────┘
                                ↓
                    ┌───────────────────────┐
                    │   用户输入账号密码     │
                    │   username: admin      │
                    │   password: 123456     │
                    └───────────┬───────────┘
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│              2. 前端调用登录接口（psi-login服务）                 │
│                                                                  │
│  POST /login/do-login                                            │
│  {                                                               │
│    "username": "admin",                                          │
│    "password": "123456",                                         │
│    "captchaKey": "xxx",                                          │
│    "captchaCode": "1234"                                         │
│  }                                                               │
└───────────────────────────────┬─────────────────────────────────┘
                                ↓
                    ┌───────────────────────┐
                    │   验证验证码是否正确   │
                    └───────────┬───────────┘
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│       3. 登录服务调用 OAuth2 服务获取 Token                       │
│                                                                  │
│  POST http://localhost:8100/oauth/token                         │
│  {                                                               │
│    "grant_type": "password",      ← 密码模式                     │
│    "username": "admin",            ← 用户名                      │
│    "password": "123456",           ← 密码                        │
│    "client_id": "psi-client",      ← 客户端ID                    │
│    "client_secret": "psi-secret",  ← 客户端密钥                  │
│    "scope": "all"                  ← 授权范围                    │
│  }                                                               │
└───────────────────────────────┬─────────────────────────────────┘
                                ↓
                    ┌───────────────────────┐
                    │  OAuth2服务处理:      │
                    │  1. 验证客户端         │
                    │  2. 验证用户账号密码   │
                    │  3. 查询用户权限       │
                    │  4. 生成JWT Token      │
                    └───────────┬───────────┘
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│                     4. 返回 Token 信息                           │
│                                                                  │
│  {                                                               │
│    "access_token": "eyJhbGci...",      ← 访问令牌（2小时）       │
│    "token_type": "bearer",              ← Token类型              │
│    "refresh_token": "eyJhbGci...",     ← 刷新令牌（7天）         │
│    "expires_in": 7199,                  ← 过期时间（秒）         │
│    "scope": "all",                      ← 授权范围               │
│    "jti": "xxx-xxx-xxx"                 ← Token ID               │
│  }                                                               │
└───────────────────────────────┬─────────────────────────────────┘
                                ↓
                    ┌───────────────────────┐
                    │  前端保存Token:        │
                    │  localStorage.setItem( │
                    │    'access_token',     │
                    │    token               │
                    │  )                     │
                    └───────────┬───────────┘
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│              5. 访问业务接口（携带Token）                         │
│                                                                  │
│  GET /api/user/query-list                                        │
│  Headers: {                                                      │
│    "Authorization": "Bearer eyJhbGci..."  ← 携带Token            │
│  }                                                               │
└───────────────────────────────┬─────────────────────────────────┘
                                ↓
                    ┌───────────────────────┐
                    │  网关验证Token:        │
                    │  1. 解析JWT            │
                    │  2. 验证签名           │
                    │  3. 检查过期时间       │
                    │  4. 提取用户信息       │
                    └───────────┬───────────┘
                                ↓
                            验证通过
                                ↓
                    ┌───────────────────────┐
                    │  转发到业务服务        │
                    │  (带上用户信息)        │
                    └───────────┬───────────┘
                                ↓
                    ┌───────────────────────┐
                    │  业务服务处理请求      │
                    │  返回数据              │
                    └───────────┬───────────┘
                                ↓
                    ┌───────────────────────┐
                    │  前端接收数据          │
                    │  渲染页面              │
                    └───────────────────────┘
```

---

## 💻 **代码实现示例**

### 后端：OAuth2 配置

**位置：** `psi-oauth2/src/main/java/com/zeroone/star/oauth2/config/Oauth2Config.java`

```java
@Configuration
@EnableAuthorizationServer  // 启用OAuth2授权服务器
public class Oauth2Config extends AuthorizationServerConfigurerAdapter {

    @Autowired
    private AuthenticationManager authenticationManager;  // 认证管理器

    @Autowired
    private UserDetailsService userDetailsService;  // 用户服务

    @Autowired
    private TokenStore tokenStore;  // Token存储（可以是内存、Redis、数据库）

    @Override
    public void configure(ClientDetailsServiceConfigurer clients) throws Exception {
        // 配置客户端信息
        clients.inMemory()  // 客户端信息存储在内存
            .withClient("psi-client")                   // 客户端ID
            .secret(passwordEncoder.encode("psi-secret")) // 客户端密钥（加密）
            .authorizedGrantTypes(
                "password",          // 密码模式
                "refresh_token",     // 刷新Token
                "authorization_code" // 授权码模式
            )
            .scopes("all")           // 授权范围
            .accessTokenValiditySeconds(7200)    // Access Token有效期：2小时
            .refreshTokenValiditySeconds(604800);  // Refresh Token有效期：7天
    }

    @Override
    public void configure(AuthorizationServerEndpointsConfigurer endpoints) {
        // 配置Token端点
        endpoints
            .authenticationManager(authenticationManager)  // 认证管理器
            .userDetailsService(userDetailsService)        // 用户服务
            .tokenStore(tokenStore)                        // Token存储
            .accessTokenConverter(jwtAccessTokenConverter());  // JWT转换器
    }

    @Bean
    public JwtAccessTokenConverter jwtAccessTokenConverter() {
        // JWT转换器（使用RSA签名）
        JwtAccessTokenConverter converter = new JwtAccessTokenConverter();

        // 加载密钥库（包含公钥和私钥）
        KeyStoreKeyFactory keyStoreKeyFactory = new KeyStoreKeyFactory(
            new ClassPathResource("jwt.jks"),  // 密钥库文件
            "01star".toCharArray()              // 密钥库密码
        );

        converter.setKeyPair(keyStoreKeyFactory.getKeyPair("oauth2-jwt"));  // 设置密钥对
        return converter;
    }
}
```

---

### 前端：Token 管理

**位置：** `psi-frontend/src/apis/login/index.ts`

```typescript
import http from "../http";
import type { LoginDTO, LoginVO, TokenVO } from "./type";

// 登录接口
export const login = async (loginData: LoginDTO): Promise<LoginVO> => {
  try {
    // 1. 调用登录接口
    const response = await http.post<LoginVO>("/login/do-login", loginData);

    // 2. 保存Token到localStorage
    if (response.code === 200) {
      localStorage.setItem("access_token", response.data.token);
      localStorage.setItem("refresh_token", response.data.refreshToken);
      localStorage.setItem("user_info", JSON.stringify(response.data.userInfo));
    }

    return response;
  } catch (error) {
    throw error;
  }
};

// 刷新Token
export const refreshToken = async (): Promise<TokenVO> => {
  const refreshToken = localStorage.getItem("refresh_token");

  const response = await http.post<TokenVO>("/oauth/token", {
    grant_type: "refresh_token",
    refresh_token: refreshToken,
  });

  if (response.code === 200) {
    // 更新Token
    localStorage.setItem("access_token", response.data.accessToken);
    localStorage.setItem("refresh_token", response.data.refreshToken);
  }

  return response;
};

// 登出
export const logout = () => {
  localStorage.removeItem("access_token");
  localStorage.removeItem("refresh_token");
  localStorage.removeItem("user_info");
};
```

---

### 前端：Axios 拦截器（自动添加 Token）

**位置：** `psi-frontend/src/apis/http.ts`

```typescript
import axios from "axios";
import { ElMessage } from "element-plus";
import router from "@/router";

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080",
  timeout: 10000,
});

// 请求拦截器：自动添加Token
http.interceptors.request.use(
  (config) => {
    // 从localStorage获取Token
    const token = localStorage.getItem("access_token");

    if (token) {
      // 添加到请求头
      config.headers.Authorization = `Bearer ${token}`;
    }

    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// 响应拦截器：处理Token过期
http.interceptors.response.use(
  (response) => {
    return response.data;
  },
  async (error) => {
    const { response } = error;

    if (response?.status === 401) {
      // Token过期或无效

      // 尝试刷新Token
      const refreshToken = localStorage.getItem("refresh_token");

      if (refreshToken) {
        try {
          // 调用刷新Token接口
          const newToken = await refreshTokenApi();

          // 重新发送原请求
          const originalRequest = error.config;
          originalRequest.headers.Authorization = `Bearer ${newToken.access_token}`;
          return http(originalRequest);
        } catch (refreshError) {
          // 刷新失败，跳转登录页
          ElMessage.error("登录已过期，请重新登录");
          localStorage.clear();
          router.push("/login");
        }
      } else {
        // 没有刷新Token，直接跳转登录
        router.push("/login");
      }
    }

    return Promise.reject(error);
  }
);

export default http;
```

---

## 🔒 **安全机制**

### 1. JWT 签名验证

**RSA 非对称加密：**

```
生成Token（OAuth2服务）：
使用私钥（Private Key）签名
  ↓
Token = Header.Payload.Signature
  ↓
Signature = RSA256(Header.Payload, 私钥)

验证Token（网关服务）：
使用公钥（Public Key）验证
  ↓
解析Token，提取Signature
  ↓
重新计算：RSA256(Header.Payload, 公钥)
  ↓
比较计算结果 == 原Signature？
  ↓
相同 → Token有效
不同 → Token被篡改，拒绝访问
```

**密钥文件：**

```
psi-oauth2/src/main/resources/
├── jwt.jks           ← 密钥库（包含公钥和私钥）
└── jwt.jks.old       ← 备份密钥库
```

### 2. Token 过期机制

```java
// Access Token 过期时间：2小时
access-token-validity-seconds: 7200

// Refresh Token 过期时间：7天
refresh-token-validity-seconds: 604800

时间轴：
0分钟    登录获取Token
  ↓
120分钟  Access Token过期
  ↓      前端自动用Refresh Token刷新
  ↓      获取新的Access Token
  ↓
7天      Refresh Token也过期
  ↓      必须重新登录
```

### 3. 权限控制

**基于角色的访问控制（RBAC）：**

```
用户(User) ←→ 角色(Role) ←→ 菜单/权限(Menu/Permission)

示例：
用户: admin
  └─ 角色: 管理员(ROLE_ADMIN)
      └─ 权限:
          - sys:user:add     (新增用户)
          - sys:user:edit    (编辑用户)
          - sys:user:delete  (删除用户)
          - sys:role:view    (查看角色)
          - ...

用户: staff
  └─ 角色: 员工(ROLE_STAFF)
      └─ 权限:
          - sys:user:view    (查看用户)
          - psi:product:view (查看产品)
```

**权限验证注解：**

```java
@RestController
@RequestMapping("/user")
public class UserController {

    @PreAuthorize("hasAuthority('sys:user:add')")  // 需要新增用户权限
    @PostMapping("/add-user")
    public JsonVO<String> addUser(@RequestBody UserDTO user) {
        // 只有拥有 sys:user:add 权限的用户才能访问
        return userService.add(user);
    }

    @PreAuthorize("hasRole('ROLE_ADMIN')")  // 需要管理员角色
    @DeleteMapping("/remove-user/{id}")
    public JsonVO<String> removeUser(@PathVariable Long id) {
        // 只有管理员才能删除用户
        return userService.remove(id);
    }
}
```

---

## 🛠️ **实战示例**

### 示例 1：用户登录

**1. 前端代码：**

```vue
<template>
  <el-form :model="loginForm" @submit.prevent="handleLogin">
    <el-form-item label="用户名">
      <el-input v-model="loginForm.username" />
    </el-form-item>

    <el-form-item label="密码">
      <el-input v-model="loginForm.password" type="password" />
    </el-form-item>

    <el-form-item>
      <el-button type="primary" @click="handleLogin">登录</el-button>
    </el-form-item>
  </el-form>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { useRouter } from "vue-router";
import { login } from "@/apis/login";
import { ElMessage } from "element-plus";

const router = useRouter();
const loginForm = ref({
  username: "",
  password: "",
});

const handleLogin = async () => {
  try {
    const result = await login(loginForm.value);

    if (result.code === 200) {
      ElMessage.success("登录成功");
      router.push("/home");
    } else {
      ElMessage.error(result.message || "登录失败");
    }
  } catch (error) {
    ElMessage.error("网络错误");
  }
};
</script>
```

**2. 网络请求：**

```
请求：
POST http://localhost:8101/login/do-login
Content-Type: application/json

{
  "username": "admin",
  "password": "123456"
}

响应：
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
    "userInfo": {
      "id": 1,
      "username": "admin",
      "nickname": "管理员"
    },
    "menus": [...]
  }
}
```

---

### 示例 2：访问受保护的资源

**1. 前端代码：**

```typescript
import http from "@/apis/http";

// 查询用户列表（需要登录）
export const queryUserList = async () => {
  // http.ts 中的拦截器会自动添加 Authorization 头
  return http.get("/user/query-list");
};
```

**2. 网络请求：**

```
请求：
GET http://localhost:8080/api/user/query-list
Authorization: Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...
                     ↑
                     自动添加的Token
```

**3. 网关处理：**

```java
// 网关验证Token
public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    String auth = exchange.getRequest().getHeaders().getFirst("Authorization");

    if (auth == null || !auth.startsWith("Bearer ")) {
        // 没有Token，返回401
        return unauthorized(exchange);
    }

    String token = auth.replace("Bearer ", "");

    try {
        // 使用公钥验证JWT签名
        Jwt jwt = JwtHelper.decode(token);
        String publicKey = "-----BEGIN PUBLIC KEY-----\n...";
        JwtHelper.verify(token, new RsaVerifier(publicKey));

        // Token有效，继续请求
        return chain.filter(exchange);

    } catch (InvalidTokenException e) {
        // Token无效
        return unauthorized(exchange);
    }
}
```

---

## ❓ **常见问题**

### Q1: OAuth2 和 Session 的区别？

| 特性         | Session                   | OAuth2 + JWT    |
| ------------ | ------------------------- | --------------- |
| **存储位置** | 服务器端                  | 客户端          |
| **扩展性**   | ❌ 差（需要共享 Session） | ✅ 好（无状态） |
| **性能**     | ❌ 每次都查数据库/Redis   | ✅ 无需查询     |
| **跨域**     | ❌ 不方便                 | ✅ 方便         |
| **移动端**   | ❌ 不友好                 | ✅ 友好         |
| **安全性**   | ⭐⭐⭐⭐                  | ⭐⭐⭐⭐⭐      |

### Q2: 为什么需要 Refresh Token？

**原因：**

1. **Access Token 有效期短**（2 小时）- 提高安全性
2. **频繁登录体验差** - 用户不想每 2 小时登录一次
3. **Refresh Token 有效期长**（7 天）- 平衡安全和体验

**工作方式：**

```
Access Token 快过期
  ↓
前端检测到（或收到401错误）
  ↓
自动用 Refresh Token 刷新
  ↓
获取新的 Access Token
  ↓
用户无感知，继续使用
```

### Q3: Token 存储在哪里？

**前端存储方案：**

| 位置               | 优点                   | 缺点            | 推荐     |
| ------------------ | ---------------------- | --------------- | -------- |
| **localStorage**   | 持久化，不过期         | 容易被 XSS 攻击 | ⭐⭐⭐   |
| **sessionStorage** | 关闭浏览器自动清除     | 不持久化        | ⭐⭐     |
| **Cookie**         | 可设置 HttpOnly 防 XSS | 跨域问题        | ⭐⭐⭐⭐ |
| **内存（变量）**   | 最安全                 | 刷新页面丢失    | ⭐       |

**本项目使用：** `localStorage`（已在代码中实现）

**安全建议：**

```typescript
// 设置Token过期时间
const expiresAt = Date.now() + 7200 * 1000; // 2小时后
localStorage.setItem("token_expires_at", expiresAt.toString());

// 使用前检查是否过期
const isTokenExpired = () => {
  const expiresAt = localStorage.getItem("token_expires_at");
  return Date.now() > Number(expiresAt);
};
```

### Q4: 如何防止 Token 被盗用？

**安全措施：**

1. **HTTPS 传输**

   ```
   所有Token传输必须使用HTTPS
   → 防止中间人截获Token
   ```

2. **短有效期**

   ```
   Access Token 只有2小时有效期
   → 即使被盗，影响时间有限
   ```

3. **IP 绑定**（可选）

   ```java
   // 生成Token时记录IP
   claims.put("ip", request.getRemoteAddr());

   // 验证Token时检查IP
   if (!token.getIp().equals(request.getRemoteAddr())) {
       throw new InvalidTokenException("IP不匹配");
   }
   ```

4. **设备指纹**（可选）

   ```typescript
   // 生成设备指纹
   const deviceId = MD5(userAgent + screenResolution + ...)

   // 登录时发送设备指纹
   login({ username, password, deviceId })
   ```

---

## 🎓 **核心概念总结**

### OAuth2 vs 传统登录

**传统登录：**

```
用户 → 输入账号密码 → 服务器验证 → 创建Session → 返回SessionID → 保存Cookie
          ↓
     每次请求携带SessionID → 服务器查Session → 验证身份
```

**OAuth2 登录：**

```
用户 → 输入账号密码 → OAuth2验证 → 生成JWT Token → 返回Token → 保存localStorage
          ↓
     每次请求携带Token → 网关验证Token（无需查库） → 放行请求
```

### JWT 的优势

```
✅ 无状态：不需要服务器端存储Session
✅ 跨域友好：可以跨不同域名使用
✅ 性能好：不需要每次查询数据库
✅ 扩展性强：适合微服务架构
✅ 移动端友好：APP、小程序都能用
```

---

## 📖 **扩展阅读**

### 官方文档

- **OAuth2 规范：** https://oauth.net/2/
- **RFC 6749：** https://tools.ietf.org/html/rfc6749
- **JWT 规范：** https://jwt.io/
- **Spring Security OAuth2：** https://spring.io/projects/spring-security-oauth

### 推荐文章

- 《OAuth2.0 的四种方式》- 阮一峰
- 《JSON Web Token 入门教程》- 阮一峰
- 《Spring Security OAuth2 实战》

---

## 🎯 **在本项目中的应用总结**

### 使用的模式

✅ **密码模式（Password Grant）**

- 用户直接输入账号密码
- 适合内部系统（进销存管理系统）

### 核心组件

1. **psi-oauth2**：OAuth2 认证服务器（端口 8100）
2. **psi-gateway**：Token 验证和路由转发（端口 8080）
3. **psi-login**：登录业务逻辑（端口 8101）

### Token 类型

- **Access Token**：访问令牌，有效期 2 小时
- **Refresh Token**：刷新令牌，有效期 7 天

### 加密方式

- **RSA 非对称加密**：私钥签名，公钥验证
- **密钥文件**：`jwt.jks`（密钥库）

### 权限模型

- **RBAC**：基于角色的访问控制
- **用户 → 角色 → 权限**

---

**文档创建时间：** 2025-10-16 18:25  
**适用项目：** Zero One PSI 进销存管理系统  
**OAuth2 服务端口：** 8100
