# PiPal

[English](README.md) · 简体中文

PiPal 是基于 [PiRC v0.7.0](https://github.com/pirc-dev/pirc) 的独立修改版，用于通过 Tailscale 和自建 relay，在 Android 手机上查看和控制 [pi](https://pi.dev) 编码代理会话。

PiPal 与 PiRC 或 Justino Ltd 无隶属关系，也未获得其背书。PiRC 的名称和图标仍属于其权利人，见 [TRADEMARKS.md](TRADEMARKS.md)。

## PiPal 做了哪些修改

- 移动端品牌改为 **PiPal**，替换启动图标。
- 用可配置的 [ntfy](https://ntfy.sh/) WebSocket 前台服务替代 FCM 推送。
- 支持断线重连补唤醒、开机自启和通知点击进入会话。
- 保留上游经典聊天界面与自建 relay 协议。
- 移除 FCM 依赖和未使用的 `google-services.json`。

本分支不包含上游尚未正式发布的同步代码。

## 组件与许可证

本仓库各组件的许可证不同：

| 范围 | 许可证 |
| --- | --- |
| 默认仓库许可，包括推送网关和扩展 | MIT（[LICENSE](LICENSE)） |
| 移动应用 `app/` | GPL-3.0-only（[app/LICENSE](app/LICENSE)） |
| relay 服务端和 Web 应用 | AGPL-3.0-only（各目录保留 `LICENSE` 和 `COPYRIGHT`） |
| 随仓库附带的第三方代码 | 见 [NOTICE](NOTICE) 与 `third_party/` |

再分发时必须保留原版权、许可证和通知。发布 PiPal APK 时，必须同时提供该构建对应的完整源码。如果向用户提供修改后的 AGPL relay 或 Web 网络服务，还应在服务界面显著提供对应源码获取入口。

## 自建部署概览

```text
Android PiPal -- Tailscale --> 自建 relay <-- pi + pirc-extension
       |
       +-- 可选 ntfy WebSocket --> NAS 上的 ntfy 服务
```

relay 只监听私有网络，Android App 通过加入链接连接。ntfy 仅用于唤醒通知，会话内容仍通过 relay 传输。

relay 和扩展部署可参考上游 [自建指南](https://github.com/pirc-dev/pirc/blob/v0.7.0/docs/self-hosting.md)。PiPal Android 配置见下文。

## 构建 Android App

环境要求：Flutter、JDK 17、Android SDK，以及自己的签名密钥。不要提交签名凭据。

```sh
cd app
flutter pub get
flutter build apk --release \
  --dart-define=PIRC_STORE=false
```

开发时可先构建 debug 或未签名包。release 构建需要配置现有 Gradle 签名环境变量：

- `PIRC_UPLOAD_KEYSTORE`
- `PIRC_UPLOAD_KEYSTORE_PASSWORD`
- `PIRC_UPLOAD_KEY_ALIAS`（可选）

为兼容上游安装和加入流程，applicationId 保持 `dev.pirc.app`。

### 可选的 ntfy 推送

**推送默认关闭。** 启用时，在构建参数中提供 ntfy 服务器地址：

```sh
flutter build apk --release \
  --dart-define=PIRC_STORE=false \
  --dart-define=PIRC_GATEWAY=https://push.example.com \
  --dart-define=PIRC_NTFY_BASE_URL=https://ntfy.example.com
```

- `PIRC_GATEWAY`：用于注册手机推送端点的 PiPal 兼容网关。
- `PIRC_NTFY_BASE_URL`：ntfy 的 HTTP(S) 基础地址，不带末尾 `/`。非可信私有网络外建议使用 HTTPS/WSS。
- 使用 `http://` 时构建会允许 Android 明文流量；地址为空或使用 HTTPS 时默认禁止明文流量。
- App 会创建随机主题，并在连接期间显示前台服务通知。
- 网关必须支持本仓库新增的 `ntfy` 平台，并将唤醒请求转发到同一台 ntfy 服务器。

Android 系统设置：允许 PiPal 和 Tailscale 后台运行，关闭 PiPal 电池优化，并开启 Tailscale 的「始终开启 VPN」。各厂商后台策略不同，系统杀死 App 或断开 VPN 时无法保证通知送达。

## 开发检查

```sh
pnpm install
bash sh/generate.sh
node_modules/.bin/buf generate --template buf.gen.dart.yaml
cd app
TZ=UTC flutter test
```

推送网关测试：

```sh
cd relay
go test ./internal/gateway ./internal/server
```

## 上游与修改说明

上游仓库：<https://github.com/pirc-dev/pirc>  
基线版本：`v0.7.0`  
基线提交：`ee431404d052940391079e185e1ae23aca29084d`

PiPal 修改于 2026 年，详见 [UPSTREAM.md](UPSTREAM.md) 和 Git 历史。上游版权与许可通知保留在各目录中。

## 安全

不要在 Issue 或 Pull Request 中提交私钥、签名密钥、令牌、服务账号文件、私人网络地址或备份，见 [SECURITY.md](SECURITY.md)。

## 图标来源

PiPal 启动图标源自 [earendil-works/pi](https://github.com/earendil-works/pi) 仓库的 MIT 许可 logo（© 2026 Earendil Inc.）。源文件、许可证和衍生说明见 [assets/branding/](assets/branding/PROVENANCE.md)。
