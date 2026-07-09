# Docker & Kubernetes 工程师项目实战 100 题

> 根据「DevOps 工程师完整学习体系」设计，从 Docker 基础到 Kubernetes 生产级部署，覆盖容器化、编排、监控、CI/CD 全链路核心技能

---

## 第一阶段：Docker 容器基础（项目 1-20）

### 项目 1：Docker 环境搭建与基础操作
**知识点**：Docker 安装、镜像操作、容器生命周期
**需求**：
- 在 Linux 系统上安装 Docker（使用官方安装脚本）
- 验证安装：`docker version`、`docker info`
- 拉取第一个镜像：`docker pull nginx`
- 运行第一个容器：`docker run hello-world`
- 掌握容器基本操作：run、ps、stop、start、restart、rm
- **验收**：成功运行 nginx 容器，访问默认页面

### 项目 2：Dockerfile 编写入门
**知识点**：Dockerfile 指令、镜像构建、多阶段构建
**需求**：
- 编写 Dockerfile 将一个静态 HTML 网站打包成镜像
- 基础指令：FROM、RUN、COPY、WORKDIR、EXPOSE、CMD
- 使用 `docker build` 构建镜像
- 使用 `docker images` 查看镜像信息
- 使用 `docker history` 分析镜像层
- **验收**：构建成功的镜像大小 < 50MB

### 项目 3：Nginx 静态网站容器化
**知识点**：Nginx 配置、静态文件服务、端口映射
**需求**：
- 编写 Dockerfile 构建 Nginx 镜像
- 配置 Nginx：反向代理、gzip 压缩、缓存
- 使用自定义 nginx.conf
- 支持热更新：挂载本地配置文件
- **验收**：修改本地 HTML 文件，刷新页面即时生效

### 项目 4：Node.js 应用容器化
**知识点**：Node 基础镜像、应用打包、环境变量
**需求**：
- 将一个 Express/ FastAPI Node.js 应用容器化
- 使用 .dockerignore 排除 node_modules
- 利用构建缓存：先 COPY package.json 再 COPY 代码
- 设置 NODE_ENV=production
- **验收**：容器内应用正常启动，能响应 HTTP 请求

### 项目 5：Python 应用容器化
**知识点**：Python 基础镜像、依赖安装、虚拟环境
**需求**：
- 将 Flask/Django 应用容器化
- 使用 requirements.txt 管理依赖
- 分离开发/生产环境 Dockerfile
- 使用 Python 多版本（3.9/3.11/3.12）
- **验收**：应用正常运行，能连接数据库

### 项目 6：Java 应用容器化
**知识点**：Java 基础镜像、Maven/Gradle 打包、JAR 部署
**需求**：
- 将 Spring Boot 应用容器化
- 使用多阶段构建：构建阶段 + 运行阶段
- 利用 Maven/Gradle 缓存加速构建
- 生产镜像基于 JDK slim 或 JRE alpine
- **验收**：最终镜像 < 300MB

### 项目 7：Go 应用容器化
**知识点**：Go 交叉编译、CGO 禁用、多架构构建
**需求**：
- 将 Go 应用容器化
- 使用 CGO_ENABLED=0 实现纯静态编译
- 利用 Docker BuildKit 多平台构建
- 构建结果直接 COPY 不需要编译器
- **验收**：最终镜像 < 20MB

### 项目 8：Docker 网络详解
**知识点**：bridge、host、none、容器通信、端口映射
**需求**：
- 创建自定义 bridge 网络
- 让两个容器通过自定义网络通信
- 测试容器间 DNS 解析
- 对比 bridge 和 host 网络性能差异
- 暴露端口给宿主机访问
- **验收**：宿主机 curl localhost:port 能访问容器内服务

### 项目 9：Docker 数据卷实战
**知识点**：数据卷、绑定挂载、卷备份恢复
**需求**：
- 创建并使用 Docker volume
- 绑定挂载本地目录到容器
- 验证数据持久化（容器删除数据不丢失）
- 备份和恢复 volume 数据
- 理解 tmpfs 挂载（内存文件系统）
- **验收**：容器删除重建后数据完整保留

### 项目 10：Docker Compose 编排入门
**知识点**：docker-compose.yml、服务编排、依赖关系
**需求**：
- 编写 docker-compose.yml 定义服务
- 启动/停止/重启服务集群
- 查看服务日志：`docker-compose logs`
- 扩缩容服务：`docker-compose up --scale`
- **验收**：一键启动 WordPress + MySQL 完整博客

### 项目 11：Docker Compose 多服务应用
**知识点**：多容器编排、网络配置、环境变量
**需求**：
- 编排 LNMP（Linux + Nginx + MySQL + PHP）架构
- 配置 MySQL 初始化脚本
- 配置 Nginx 反向代理 PHP-FPM
- 使用 .env 文件管理敏感配置
- **验收**：访问 nginx 能正常解析 PHP

### 项目 12：Redis 集群容器化
**知识点**：Redis 配置、持久化、主从复制
**需求**：
- 使用 Docker Compose 搭建 Redis 主从集群
- 配置 Redis 持久化（RDB + AOF）
- 配置 Redis 密码认证
- 使用 redis-cli 验证主从同步
- **验收**：主节点写入，从节点自动同步

### 项目 13：MySQL 容器化与数据持久化
**知识点**：MySQL 配置、初始化脚本、数据持久化
**需求**：
- 容器化 MySQL 并配置持久化存储
- 挂载配置文件 my.cnf
- 初始化数据库和用户
- 配置定时备份脚本
- **验收**：删除容器后重建，数据完整保留

### 项目 14：RabbitMQ 消息队列容器化
**知识点**：RabbitMQ 配置、管理界面、用户权限
**需求**：
- 容器化 RabbitMQ
- 启用管理界面插件
- 创建用户和虚拟主机
- 配置消息持久化和内存限制
- **验收**：管理界面能登录，可发送/消费消息

### 项目 15：MinIO 对象存储容器化
**知识点**：MinIO 配置、SDK 对接、存储桶策略
**需求**：
- 容器化 MinIO 对象存储
- 配置访问密钥和存储桶
- 使用 mc 客户端管理存储
- 编写 Python/Java SDK 对接示例
- **验收**：能上传/下载/删除文件

### 项目 16：Registry 私有镜像仓库
**知识点**：Docker Registry、Harbor、镜像推送拉取
**需求**：
- 搭建私有 Docker Registry
- 配置 HTTPS（使用自签名证书）
- 配置认证（Basic Auth）
- 推送/拉取镜像
- 清理无用镜像（gc）
- **验收**：本地 docker push/pull 成功

### 项目 17：Dockerfile 优化实战
**知识点**：镜像优化、分层缓存、构建速度
**需求**：
- 优化 Dockerfile 减少镜像体积
- 合并 RUN 指令减少层数
- 清理缓存和临时文件
- 使用更小的基础镜像（alpine/slim）
- 分析优化前后镜像大小对比
- **验收**：优化后镜像体积减少 > 50%

### 项目 18：多阶段构建实战
**知识点**：多阶段构建、构建参数、产物分离
**需求**：
- 实现 Java/Go 应用的多阶段构建
- 分离构建环境和运行环境
- 利用多架构基础镜像
- 最终镜像不包含构建工具
- **验收**：最终镜像只包含运行时，不包含源代码

### 项目 19：Docker 安全加固
**知识点**：非 root 用户、最小权限、镜像扫描
**需求**：
- 以非 root 用户运行容器
- 使用只读文件系统（--read-only）
- 限制容器 capabilities
- 使用 Trivy 扫描镜像漏洞
- 配置容器资源限制（CPU/内存）
- **验收**：容器无法修改宿主机文件

### 项目 20：Docker 日志与监控
**知识点**：日志驱动、资源监控、性能调优
**需求**：
- 配置 Docker 日志驱动（json-file/syslog/fluentd）
- 配置日志轮转（max-size/max-file）
- 使用 docker stats 监控资源使用
- 集成 Prometheus 监控 Docker
- **验收**：能看到容器 CPU/内存/网络/IO 实时数据

---

## 第二阶段：Kubernetes 核心（项目 21-40）

### 项目 21：Kubernetes 集群搭建
**知识点**：kubeadm、集群初始化、节点加入
**需求**：
- 使用 kubeadm 搭建 K8s 集群（一主多节点）
- 配置 kubelet、kubectl、kube-proxy
- 安装网络插件（Calico/Flannel）
- 验证集群状态：`kubectl get nodes`
- **验收**：所有节点状态为 Ready

### 项目 22：kubectl 基础操作
**知识点**：kubectl 配置、常用命令、资源操作
**需求**：
- 配置 kubectl 连接集群（kubeconfig）
- 常用命令：get/describe/apply/delete/edit
- 资源创建、查看、更新、删除
- 使用标签（label）和选择器（selector）
- **验收**：能用 kubectl 操作所有基础资源

### 项目 23：Pod 深入理解
**知识点**：Pod 生命周期、探针、资源限制
**需求**：
- 创建 Pod 并理解其生命周期
- 配置 livenessProbe 和 readinessProbe
- 设置资源请求和限制（requests/limits）
- 配置 initContainers 初始化容器
- 使用 env 和 envFrom 注入环境变量
- **验收**：Pod 启动前完成初始化，探针失败能重启

### 项目 24：Deployment 声明式更新
**知识点**：Deployment、滚动更新、回滚
**需求**：
- 创建 Deployment 并管理副本
- 执行滚动更新（rolling update）
- 查看更新历史并回滚
- 配置 RollingUpdate 策略（maxSurge/maxUnavailable）
- 暂停和恢复更新
- **验收**：更新过程中服务不中断

### 项目 25：Service 服务发现
**知识点**：ClusterIP、NodePort、LoadBalancer
**需求**：
- 创建 ClusterIP Service
- 创建 NodePort Service
- 创建 LoadBalancer Service（云环境）
- 验证服务间通信
- 理解 Endpoint 机制
- **验收**：不同类型 Service 都能正常访问应用

### 项目 26：Ingress 流量入口
**知识点**：Ingress Controller、Nginx Ingress、路径路由
**需求**：
- 安装 Nginx Ingress Controller
- 创建 Ingress 规则（基于路径/主机名）
- 配置 HTTPS（TLS 证书）
- 配置重定向和重写规则
- 使用 annotations 自定义配置
- **验收**：通过域名访问不同服务

### 项目 27：ConfigMap 配置管理
**知识点**：ConfigMap、配置注入、配置热更新
**需求**：
- 创建 ConfigMap（命令行/YAML）
- 通过环境变量注入配置
- 通过 volume 挂载配置文件
- 配置热更新（reload）
- **验收**：修改 ConfigMap 后应用自动加载新配置

### 项目 28：Secret 敏感信息
**知识点**：Secret、Opaque 类型、TLS Secret
**需求**：
- 创建 Opaque Secret（key-value）
- 创建 TLS Secret（证书）
- 通过环境变量使用 Secret
- 通过 volume 挂载 Secret
- 配置 imagePullSecrets
- **验收**：应用能读取到敏感配置

### 项目 29：PersistentVolume 数据持久化
**知识点**：PV、PVC、StorageClass、动态 Provisioning
**需求**：
- 创建 PersistentVolume（静态）
- 创建 PersistentVolumeClaim
- 在 Pod 中使用 PVC
- 创建 StorageClass（nfs/hostPath）
- 验证动态 Provisioning
- **验收**：Pod 重启后数据不丢失

### 项目 30：StatefulSet 有状态应用
**知识点**：StatefulSet、稳定的网络标识、稳定的存储
**需求**：
- 创建 StatefulSet 部署有状态应用
- 理解稳定的主机名和网络标识
- 配置 Headless Service
- 扩缩容 StatefulSet
- 使用 PVC Template
- **验收**：有状态应用正常运行，数据持久化

### 项目 31：DaemonSet 节点守护
**知识点**：DaemonSet、节点级守护进程
**需求**：
- 创建 DaemonSet 部署日志收集器
- 理解 DaemonSet 调度机制
- 配置节点选择器和污点容忍
- 验证每个节点运行一个 Pod
- **验收**：新加入节点自动部署日志收集器

### 项目 32：Job 与 CronJob 任务调度
**知识点**：一次性任务、定时任务、并发策略
**需求**：
- 创建 Job 执行一次性任务
- 配置 Job 并发策略（Parallelism/Completions）
- 创建 CronJob 执行定时任务
- 配置 CronJob 时区和调度规则
- 查看 Job 执行历史
- **验收**：定时任务按计划执行

### 项目 33：HPA 水平自动伸缩
**知识点**：HPA、指标采集、自动扩缩容
**需求**：
- 部署 metrics-server
- 创建 HorizontalPodAutoscaler
- 配置基于 CPU/内存的伸缩策略
- 测试扩容和缩容行为
- 查看 HPA 状态和事件
- **验收**：负载增加时 Pod 自动扩容

### 项目 34：Node 调度进阶
**知识点**：节点选择、亲和性、污点容忍
**需求**：
- 配置 nodeSelector 固定 Pod 调度
- 配置 nodeAffinity 亲和性调度
- 配置污点（taints）和容忍（tolerations）
- 理解污点效果（NoSchedule/PreferNoSchedule/NoExecute）
- 配置 Pod 优先级和抢占
- **验收**：Pod 按预期调度到指定节点

### 项目 35：RBAC 权限控制
**知识点**：Role、ClusterRole、RoleBinding、ServiceAccount
**需求**：
- 创建 ServiceAccount
- 创建 Role 和 RoleBinding
- 创建 ClusterRole 和 ClusterRoleBinding
- 验证权限生效
- 理解默认 SA（default/anyuid）
- **验收**：Pod 使用自定义 SA 有预期权限

### 项目 36：ResourceQuota 和 LimitRange
**知识点**：资源配额、限制范围、命名空间配额
**需求**：
- 创建 ResourceQuota 限制命名空间资源
- 创建 LimitRange 设置默认资源限制
- 配置对象数量配额
- 验证配额生效
- **验收**：超出配额无法创建资源

### 项目 37：NetworkPolicy 网络策略
**知识点**：网络策略、隔离、Ingress/Egress 规则
**需求**：
- 安装支持 NetworkPolicy 的网络插件
- 创建默认拒绝策略
- 创建允许规则（Ingress/Egress）
- 配置 podSelector 和 namespaceSelector
- 验证策略生效
- **验收**：未授权流量被阻止

### 项目 38：Pod 安全策略
**知识点**：SecurityContext、PodSecurityPolicy/Standards
**需求**：
- 配置 Pod SecurityContext
- 配置容器级 SecurityContext
- 使用 Pod Security Standards（Restricted）
- 配置卷权限（fsGroup/supplementalGroups）
- **验收**：Pod 符合安全策略运行

### 项目 39：自定义资源和 Operator
**知识点**：CRD、Operator Pattern、手动挡管理
**需求**：
- 创建自定义资源定义（CRD）
- 编写自定义控制器逻辑
- 理解 Operator Pattern
- 使用 kubebuilder 构建 Operator
- **验收**：能管理自定义资源

### 项目 40：Kubernetes 故障排查
**知识点**：故障诊断、日志查看、事件分析
**需求**：
- 使用 describe 查看资源详情
- 查看 Pod 日志（kubectl logs）
- 查看容器内日志（kubectl exec）
- 分析 Kubernetes Events
- 使用 kubectl debug 调试
- **验收**：能定位和解决常见 K8s 故障

---

## 第三阶段：Helm 与应用管理（项目 41-55）

### 项目 41：Helm 基础入门
**知识点**：Helm 安装、Chart、Release、仓库
**需求**：
- 安装 Helm 3
- 添加官方 Chart 仓库
- 搜索和查看 Chart
- 安装/升级/回滚/卸载 Release
- 理解 Helm 架构（客户端+Tiller/CLI only）
- **验收**：使用 Helm 部署一个应用

### 项目 42：Helm Chart 开发
**知识点**：Chart 结构、values.yaml、模板语法
**需求**：
- 创建自定义 Chart
- 编写 Chart.yaml
- 定义 values.yaml
- 编写模板文件
- 调试模板渲染
- **验收**：能创建并成功部署自定义 Chart

### 项目 43：Helm 模板函数
**知识点**：模板函数、管道、默认值
**需求**：
- 使用 Helm 模板函数（default/required/quote）
- 使用管道符组合函数
- 处理默认值
- 使用逻辑函数（and/or/eq）
- 使用数学函数（add/mul/div）
- **验收**：模板能正确处理各种配置值

### 项目 44：Helm 流程控制
**知识点**：条件渲染、循环、命名模板
**需求**：
- 使用 if/else 条件渲染
- 使用 range 遍历数组和字典
- 定义命名模板（define）
- 使用 include 引用模板
- 使用 $变量引用全局值
- **验收**：模板能渲染复杂的条件配置

### 项目 45：Helm Hooks 钩子
**知识点**：Helm 生命周期、Pre/Post 钩子
**需求**：
- 理解 Helm Hook 生命周期
- 创建 pre-install/pre-upgrade 钩子
- 创建 post-install/post-delete 钩子
- 配置 Hook 权重和删除策略
- 编写 Hook 模板（Job/Pod）
- **验收**：Hook 在正确时机执行

### 项目 46：Helm 测试与验证
**知识点**：Chart 测试、测试钩子、测试用例
**需求**：
- 编写 Chart 测试
- 配置测试钩子
- 运行 helm test
- 编写复杂的测试用例
- 清理测试资源
- **验收**：测试失败能发现问题

### 项目 47：Harbor 私有镜像仓库
**知识点**：Harbor 安装、项目、镜像同步
**需求**：
- 使用 Docker Compose 安装 Harbor
- 创建项目和成员
- 配置镜像仓库认证
- 推送镜像到 Harbor
- 配置镜像复制策略
- **验收**：能从 Harbor 拉取镜像

### 项目 48：Helm + Harbor 集成
**知识点**：Helm 仓库、Chart 推送、Helm Repo
**需求**：
- 配置 Harbor 作为 Helm Repo
- 推送 Chart 到 Harbor
- 从 Harbor 安装 Chart
- 配置 Chart 同步
- 使用 helm search 搜索
- **验收**：能在 Harbor 管理和分发 Chart

### 项目 49：应用配置管理实战
**知识点**：ConfigMap 热更新、多个配置文件、环境隔离
**需求**：
- 将应用配置结构化
- 配置开发/测试/生产环境
- 实现配置热更新
- 使用 Helm 子模板管理配置
- 验证配置生效
- **验收**：不同环境使用不同配置

### 项目 50：Helm 模板库实战
**知识点**：公共模板、子模板、库 Chart
**需求**：
- 抽取公共模板为子模板
- 创建 Helm 库 Chart
- 引用库 Chart
- 维护模板一致性
- **验收**：多个 Chart 共享公共模板

---

## 第四阶段：监控与可观测性（项目 51-65）

### 项目 51：Prometheus 监控部署
**知识点**：Prometheus 安装、数据模型、配置
**需求**：
- 使用 Helm 部署 Prometheus
- 理解 Prometheus 数据模型
- 配置 scrape_configs
- 使用 PromQL 查询指标
- 查看Targets和Alerts
- **验收**：能查询到集群指标数据

### 项目 52：K8s 监控指标
**知识点**：node-exporter、kube-state-metrics、cAdvisor
**需求**：
- 部署 node-exporter 采集节点指标
- 部署 kube-state-metrics
- 部署 cAdvisor
- 验证 K8s 相关指标
- 理解指标含义
- **验收**：能看到 CPU/内存/磁盘/网络/Pod 指标

### 项目 53：应用自定义指标
**知识点**：Metrics API、Prometheus Client、应用埋点
**需求**：
- 使用 Prometheus Client 埋点（Python/Java）
- 暴露 /metrics 端点
- 配置 ServiceMonitor
- 验证自定义指标
- 编写 PromQL 查询
- **验收**：能看到应用自定义指标

### 项目 54：Grafana 仪表盘
**知识点**：Grafana 安装、数据源、面板、Dashboard
**需求**：
- 使用 Helm 部署 Grafana
- 配置 Prometheus 数据源
- 创建 Dashboard
- 添加面板（Graph/Stat/Table）
- 使用模板变量
- **验收**：Dashboard 能展示集群状态

### 项目 55：Grafana 告警规则
**知识点**：Alerting Rules、通知渠道、告警模板
**需求**：
- 创建 Grafana Alerting Rules
- 配置 Alertmanager 通知
- 发送测试告警
- 使用告警模板
- 管理告警状态
- **验收**：告警能正确发送到钉钉/企业微信

### 项目 56：AlertManager 告警聚合
**知识点**：AlertManager 配置、路由、静默
**需求**：
- 配置 AlertManager 路由规则
- 配置接收者（email/钉钉/webhook）
- 设置抑制规则（Inhibit）
- 管理静默规则（Silence）
- 优化告警聚合
- **验收**：告警能按规则发送到正确接收者

### 项目 57：Kubernetes Dashboard
**知识点**：Dashboard 安装、认证、用户权限
**需求**：
- 安装 Kubernetes Dashboard
- 配置认证（Token/ kubeconfig）
- 创建 ServiceAccount 并授权
- 访问 Dashboard
- 理解 Dashboard 功能
- **验收**：能通过 Dashboard 查看集群状态

### 项目 58：Loki 日志收集
**知识点**：Loki 部署、日志收集、Grafana 展示
**需求**：
- 使用 Helm 部署 Loki
- 部署 Promtail 收集日志
- 配置日志服务发现
- 在 Grafana 查看日志
- 使用 LogQL 查询
- **验收**：能在 Grafana 查看应用日志

### 项目 59：EFK 日志栈
**知识点**：Elasticsearch、Fluentd/Fluent Bit、Kibana
**需求**：
- 部署 Elasticsearch 集群
- 部署 Fluentd/Fluent Bit
- 部署 Kibana
- 配置索引和日志解析
- 在 Kibana 查看日志
- **验收**：能在 Kibana 检索和分析日志

### 项目 60：分布式追踪
**知识点**：Jaeger、链路追踪、Span、Trace
**需求**：
- 部署 Jaeger
- 在应用中集成 OpenTelemetry
- 配置采样策略
- 查看分布式追踪
- 理解 Span 和 Trace
- **验收**：能看到完整的调用链路

---

## 第五阶段：CI/CD 与生产实践（项目 61-80）

### 项目 61：GitLab CI 基础
**知识点**：GitLab CI、.gitlab-ci.yml、Runner
**需求**：
- 安装 GitLab Runner
- 注册 Runner（Docker/Kubernetes）
- 编写 .gitlab-ci.yml
- 配置 Stages 和 Jobs
- 配置 Variables
- **验收**：CI 流水线能成功运行

### 项目 62：GitLab CI Docker 构建
**知识点**：Docker in Docker、镜像构建、镜像推送
**需求**：
- 配置 DinD (Docker in Docker)
- 在 CI 中构建 Docker 镜像
- 使用 BuildKit 加速构建
- 推送镜像到 Harbor
- 配置镜像标签
- **验收**：CI 自动构建并推送镜像

### 项目 63：GitLab CI K8s 部署
**知识点**：Kubeconfig、kubectl 部署、Helm 部署
**需求**：
- 在 CI 中配置 kubectl
- 使用 kubeconfig 认证
- 部署应用到 K8s
- 使用 Helm 部署
- 验证部署结果
- **验收**：代码提交后自动部署到 K8s

### 项目 64：ArgoCD GitOps 实践
**知识点**：ArgoCD 安装、Application、GitOps
**需求**：
- 安装 ArgoCD
- 创建 Application
- 配置 Git 仓库
- 同步应用
- 使用 ArgoCD UI
- **验收**：Git 更新自动同步到 K8s

### 项目 65：ArgoCD 自动部署
**知识点**：自动同步、健康检查、回滚
**需求**：
- 配置自动同步策略
- 配置健康检查
- 测试自动回滚
- 配置多环境部署
- 使用 ArgoCD Image Updater
- **验收**：镜像更新自动部署新版本

### 项目 66：蓝绿部署
**知识点**：蓝绿部署、Service 切换、金丝雀
**需求**：
- 实现蓝绿部署
- 切换 Service 指向
- 验证新版本
- 回滚旧版本
- **验收**：部署过程零停机

### 项目 67：金丝雀部署
**知识点**：金丝雀、流量权重、Istio 流量管理
**需求**：
- 部署金丝雀版本
- 配置流量权重
- 逐步增加流量
- 监控金丝雀指标
- 自动/手动回滚
- **验收**：新版本接收部分流量

### 项目 68：Argo Rollouts 高级部署
**知识点**：Argo Rollouts、策略、自动化
**需求**：
- 安装 Argo Rollouts
- 创建 Rollout 资源
- 配置蓝绿/金丝雀策略
- 配置自动分析
- 使用 Argo Rollouts Dashboard
- **验收**：支持高级部署策略

### 项目 69：多环境管理
**知识点**：环境隔离、多环境配置、Git 分支策略
**需求**：
- 设计多环境架构（dev/staging/prod）
- 使用 Git 分支管理环境
- 配置环境差异
- 跨环境验证
- 环境 promotion
- **验收**：不同环境使用不同配置

### 项目 70：CI/CD 流水线优化
**知识点**：构建缓存、并行执行、流水线优化
**需求**：
- 配置 Docker 构建缓存
- 并行执行独立 Job
- 优化流水线速度
- 使用 artifacts 共享数据
- 记录流水线指标
- **验收**：流水线执行时间减少 50%

---

## 第六阶段：生产级集群运维（项目 71-85）

### 项目 71：K8s 高可用集群
**知识点**：多 Master 节点、etcd 高可用、负载均衡
**需求**：
- 搭建三节点 etcd 集群
- 部署多 Master 节点
- 配置 kube-apiserver 负载均衡
- 验证高可用故障切换
- **验收**：Master 故障集群仍可用

### 项目 72：Velero 备份恢复
**知识点**：Velero 安装、备份、恢复、灾备
**需求**：
- 安装 Velero
- 备份整个命名空间
- 备份特定资源
- 恢复备份
- 配置定时备份
- **验收**：能恢复误删资源

### 项目 73：集群升级
**知识点**：K8s 版本升级、升级策略、回滚
**需求**：
- 规划升级路径
- 升级控制面组件
- 升级节点组件
- 升级网络插件
- 验证集群功能
- **验收**：平滑升级到新版本

### 项目 74：多集群管理
**知识点**：Rancher、多集群、联邦集群
**需求**：
- 安装 Rancher
- 导入已有集群
- 从 Rancher 管理集群
- 配置集群模板
- **验收**：从一个界面管理多集群

### 项目 75：K8s 网络深度理解
**知识点**：CNI、Pod 网络、Service 网络、DNS
**需求**：
- 理解 CNI 插件机制
- 分析 Pod 网络通信
- 理解 Service 网络原理
- 分析 CoreDNS 工作方式
- **验收**：能描述数据包从 Pod 到外网的完整路径

### 项目 76：存储方案选型
**知识点**：NFS、Ceph、CSI、StorageClass
**需求**：
- 部署 NFS 存储
- 配置 StorageClass
- 部署 Ceph 存储集群
- 配置 Ceph CSI
- 测试动态 Provisioning
- **验收**：能在 K8s 中使用多种存储

### 项目 77：集群安全加固
**知识点**：网络策略、Pod Security、RBAC 审计
**需求**：
- 配置 Pod Security Standards
- 实施 NetworkPolicy 最小权限
- 审计 RBAC 配置
- 配置 Audit Policy
- 扫描镜像漏洞
- **验收**：集群符合安全基线

### 项目 78：Istio 服务网格
**知识点**：Istio 安装、Sidecar、流量管理
**需求**：
- 安装 Istio
- 配置 Sidecar 自动注入
- 部署 Bookinfo 示例
- 配置 VirtualService
- 配置 DestinationRule
- **验收**：能管理服务间流量

### 项目 79：Istio 高级流量管理
**知识点**：熔断、重试、超时、流量镜像
**需求**：
- 配置熔断器（Circuit Breaker）
- 配置重试策略
- 配置超时
- 配置流量镜像
- 验证流量管理策略
- **验收**：流量异常时自动处理

### 项目 80：集群成本优化
**知识点**：资源优化、Spot 实例、右移优化
**需求**：
- 分析资源使用情况
- 配置合理的资源请求
- 使用 Spot/Preemptible 实例
- 实施 Right-sizing
- 设置预算告警
- **验收**：集群成本降低 30%

---

## 第七阶段：高级主题与实战（项目 81-100）

### 项目 81：Operator 开发入门
**知识点**：Kubebuilder、Controller、CRD
**需求**：
- 安装 Kubebuilder
- 创建 API 和 Controller
- 实现 Reconcile 逻辑
- 生成 CRD 和 RBAC
- 测试 Operator
- **验收**：能管理自定义资源

### 项目 82：KEDA 事件驱动伸缩
**知识点**：KEDA、Scaler、事件驱动
**需求**：
- 安装 KEDA
- 配置基于队列的伸缩
- 配置基于 HTTP 请求的伸缩
- 配置 Cron 定时伸缩
- 测试伸缩行为
- **验收**：能根据事件自动伸缩

### 项目 83：服务网格可观测性
**知识点**：Kiali、Jaeger、Grafana 集成
**需求**：
- 安装 Kiali
- 查看服务拓扑图
- 集成 Jaeger 链路追踪
- 查看服务指标
- 配置流量监控
- **验收**：能看到完整的服务可观测性

### 项目 84：GitOps 全流程实践
**知识点**：GitOps、ArgoCD、Flux、策略管理
**需求**：
- 建立 Git 仓库规范
- 使用 ArgoCD 同步配置
- 配置应用多环境
- 管理 Secret（Sealed Secrets/Vault）
- **验收**：Git 提交自动部署

### 项目 85：渐进式交付
**知识点**：Flagger、Canary Release、自动分析
**需求**：
- 安装 Flagger
- 配置金丝雀发布
- 配置自动分析
- 配置 A/B 测试
- 验证渐进式交付
- **验收**：新版本渐进式上线

### 项目 86：多租户隔离实践
**知识点**：命名空间隔离、NetworkPolicy、资源配额
**需求**：
- 创建租户命名空间
- 配置资源配额
- 配置 NetworkPolicy 隔离
- 配置 RBAC 权限
- **验收**：租户间完全隔离

### 项目 87：K8s 灾难恢复演练
**知识点**：备份恢复、故障切换、演练
**需求**：
- 备份 etcd 数据
- 备份应用状态
- 模拟集群故障
- 执行恢复流程
- 验证恢复完整性
- **验收**：能在 30 分钟内恢复服务

### 项目 88：性能测试与调优
**知识点**：压力测试、Perf工具、调优
**需求**：
- 使用 kubectl top 查看资源
- 部署压力测试工具
- 测试集群性能
- 识别性能瓶颈
- 实施调优措施
- **验收**：集群性能提升 50%

### 项目 89：集群问题排查与排错
**知识点**：诊断工具、常见问题、排查流程
**需求**：
- 使用 kubectl-debug 调试
- 使用 stern 查看日志
- 使用 k9s 管理集群
- 总结常见问题
- 编写故障排查手册
- **验收**：能快速定位问题

### 项目 90：自定义调度器
**知识点**：调度器框架、自定义逻辑
**需求**：
- 理解 K8s 调度器框架
- 实现自定义调度器
- 配置调度器插件
- 测试调度策略
- **验收**：Pod 使用自定义调度器

### 项目 91：容器运行时安全
**知识点**：Containerd、安全扫描、签名
**需求**：
- 从 Docker 迁移到 Containerd
- 配置 Containerd 安全
- 使用 Trivy 扫描镜像
- 配置镜像签名
- 验证容器隔离
- **验收**：Containerd 正常运行

### 项目 92：集群联邦（KubeFed）
**知识点**：联邦集群、多集群协调
**需求**：
- 安装 KubeFed
- 注册成员集群
- 联邦部署应用
- 同步资源
- 管理多集群配置
- **验收**：能跨集群部署应用

### 项目 93：Chaos Engineering
**知识点**：Chaos Mesh、故障注入、韧性测试
**需求**：
- 安装 Chaos Mesh
- 创建故障实验（Pod/Kill/Network）
- 配置定时实验
- 分析实验结果
- 提升系统韧性
- **验收**：能验证系统容错能力

### 项目 94：Policy as Code
**知识点**：OPA Gatekeeper、策略定义、合规检查
**需求**：
- 安装 OPA Gatekeeper
- 定义 Constraint 模板
- 编写合规策略
- 强制执行策略
- **验收**：不合规资源被拒绝

### 项目 95：API 网关与 Ingress
**知识点**：Kong/Traefik、API 管理、认证
**需求**：
- 部署 Kong/Traefik Ingress
- 配置 API 路由
- 配置认证（JWT/OAuth）
- 配置限流
- 配置熔断
- **验收**：能保护后端服务

### 项目 96：服务发布到云
**知识点**：EKS/GKE/ACK、云服务集成
**需求**：
- 部署到云托管 K8s（EKS/GKE/ACK）
- 配置云负载均衡器
- 配置云存储 CSI
- 配置云数据库
- **验收**：应用正常运行在云 K8s

### 项目 97：边缘计算 K8s
**知识点**：K3s、边缘节点、离线部署
**需求**：
- 安装 K3s
- 配置高可用
- 管理边缘节点
- 配置离线仓库
- **验收**：能在边缘环境运行

### 项目 98：混合云架构
**知识点**：混合云、网络打通、流量管理
**需求**：
- 设计混合云架构
- 配置网络互通
- 统一身份认证
- 配置流量调度
- **验收**：跨云统一管理

### 项目 99：自研 PaaS 平台
**知识点**：自研 PaaS、应用管理、运维自动化
**需求**：
- 设计 PaaS 架构
- 实现应用管理
- 实现日志采集
- 实现监控告警
- 实现自动部署
- **验收**：能通过 PaaS 部署应用

### 项目 100：DevOps 文化与实践
**知识点**：DevOps 文化、自动化、SRE
**需求**：
- 理解 DevOps 文化和价值
- 实施全流程自动化
- 建立 SRE 实践
- 建立值班机制
- 持续改进流程
- **验收**：能建立 DevOps 实践体系

---

## 学习进度建议

```
阶段一（项目 1-20）：Docker 容器基础 —————— 预计 3 周
阶段二（项目 21-40）：Kubernetes 核心 ————— 预计 4 周
阶段三（项目 41-55）：Helm 与应用管理 ——— 预计 2 周
阶段四（项目 51-65）：监控与可观测性 ——— 预计 2 周
阶段五（项目 61-80）：CI/CD 与生产实践 —— 预计 3 周
阶段六（项目 71-85）：生产级集群运维 —— 预计 2 周
阶段七（项目 81-100）：高级主题与实战 —— 预计 3 周
────────────────────────────────────────────────
总计：约 19 周（5 个月）完成 100 个项目
```

## 知识点覆盖总览

| 类别 | 覆盖知识点 | 项目数 |
|------|-----------|--------|
| **Docker** | 镜像构建/优化/安全/Compose/网络/存储 | 20 |
| **Kubernetes** | Pod/Deployment/Service/Ingress/ConfigMap/Secret/PV/StatefulSet/HPA/RBAC | 20 |
| **Helm** | Chart开发/模板/钩子/测试/仓库 | 10 |
| **监控告警** | Prometheus/Grafana/Loki/Jaeger/AlertManager | 10 |
| **CI/CD** | GitLab CI/ArgoCD/Argo Rollouts/蓝绿/金丝雀 | 10 |
| **运维** | 高可用/备份恢复/安全/网络/存储/集群升级 | 15 |
| **高级主题** | Operator/KEDA/Istio/Chaos/Policy/混合云 | 15 |

## 技术栈选型建议

| 组件 | 推荐技术 |
|------|----------|
| **容器运行时** | containerd / Docker Engine |
| **K8s 部署** | kubeadm / kubeadm (生产) / k3s (轻量) |
| **网络插件** | Calico (生产) / Flannel (简单) |
| **Ingress** | Nginx Ingress / Traefik |
| **监控** | Prometheus + Grafana |
| **日志** | Loki + Grafana / EFK Stack |
| **CI** | GitLab CI / GitHub Actions |
| **CD** | ArgoCD (GitOps 推荐) / Flux |
| **Helm** | Helm 3 + Harbor |
| **服务网格** | Istio (功能全) / Linkerd (轻量) |
| **存储** | Ceph / NFS / 云存储 CSI |
| **镜像仓库** | Harbor |
| **容器安全** | Trivy / Clair |
| **Chaos** | Chaos Mesh |
| **策略** | OPA Gatekeeper |

---

*文档版本：v1.0 | 基于「DevOps 工程师完整学习体系」设计 | 2026-07-09*
