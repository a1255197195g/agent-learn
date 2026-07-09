# DevOps 工程师知识体系

> 覆盖 Docker、Kubernetes、云原生、CI/CD、监控告警、Prometheus/Grafana 等核心技术栈

---

## 一、整体学习路径

```
阶段一（1-3周）：Linux 基础 + Docker 容器技术
阶段二（4-6周）：Kubernetes 容器编排
阶段三（7-8周）：云原生生态（Prometheus、Grafana、Istio、Helm）
阶段四（9-10周）：CI/CD 与 DevOps 实践
阶段五（11-12周）：生产级集群部署与运维
────────────────────────────────────────────────
总计：约 12 周完成 DevOps 工程师技能树
```

---

## 二、核心知识模块

| 模块 | 核心技能 | 应用场景 |
|------|----------|----------|
| **Linux 基础** | Shell 脚本、系统管理、网络基础 | 一切运维工作的基础 |
| **Docker 容器** | 镜像构建、数据管理、网络、存储 | 容器化应用交付 |
| **Kubernetes** | Pod/Service/Deployment、调度、网络、存储 | 容器编排与管理 |
| **云原生存储** | PV/PVC、StorageClass、CSI | 有状态应用存储 |
| **云原生网络** | CNI、Ingress、Service Mesh | 服务间通信 |
| **Helm** | Chart 开发、模板化部署 | 应用包管理 |
| **监控告警** | Prometheus、Grafana、AlertManager | 集群可观测性 |
| **日志系统** | ELK/Loki、EFK Stack | 日志收集与分析 |
| **CI/CD** | GitLab CI、Jenkins、ArgoCD | 自动化交付流水线 |
| **安全** | RBAC、网络策略、Secret 管理 | 集群安全加固 |
| **弹性伸缩** | HPA、VPA、KEDA | 自动扩缩容 |
| **服务网格** | Istio、Linkerd | 微服务治理 |

---

## 三、详细知识点地图

### 3.1 Linux 基础

#### 3.1.1 系统管理

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| Linux 发行版 | CentOS/Ubuntu/Debian | 了解 |
| 用户和用户组 | useradd/usermod/groupadd/权限 | 熟练 |
| 进程管理 | ps/top/pkill/nohup/screen | 熟练 |
| 服务管理 | systemd/init.d/service | 熟练 |
| 磁盘管理 | fdisk/mkfs/mount/lvm | 熟练 |
| 网络管理 | ip/ifconfig/netstat/ss | 熟练 |
| 软件包管理 | yum/apt/dnf/rpm | 熟练 |

#### 3.1.2 Shell 脚本

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 变量和环境变量 | 定义、引用、export | 熟练 |
| 条件判断 | if/case/test | 熟练 |
| 循环 | for/while/until | 熟练 |
| 函数 | 定义、参数、返回值 | 熟练 |
| 文本处理 | sed/awk/grep/cut/tr | 熟练 |
| 正则表达式 | 元字符、扩展正则 | 熟练 |
| 管道和重定向 | \|/>/>>/< | 熟练 |

#### 3.1.3 网络基础

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| TCP/IP 协议栈 | 三次握手/四次挥手 | 理解 |
| IP 地址和子网 | CIDR、子网掩码 | 熟练 |
| 路由和网关 | route/ip route | 理解 |
| DNS 原理 | 解析流程、记录类型 | 理解 |
| iptables | 规则链、nat 表 | 理解 |
| 端口和服务 | port/service/daemon | 熟练 |

#### 3.1.4 安全基础

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| SSH 密钥 | 生成、配置、免密登录 | 熟练 |
| 文件权限 | chmod/chown/rwx | 熟练 |
| sudo 配置 | /etc/sudoers | 理解 |
| Fail2ban | 防暴力破解 | 了解 |
| 防火墙 | ufw/firewalld | 理解 |

---

### 3.2 Docker 容器技术

#### 3.2.1 核心概念

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 容器 vs 虚拟机 | 区别、优缺点 | 理解 |
| Docker 架构 | Client/Server/Registry | 理解 |
| Docker daemon | dockerd、socket 通信 | 理解 |
| 容器生命周期 | create/start/stop/rm | 熟练 |
| 镜像分层 | UnionFS、层缓存 | 理解 |

#### 3.2.2 镜像管理

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 镜像拉取/推送 | docker pull/push | 熟练 |
| 镜像构建 | Dockerfile 编写 | 熟练 |
| 多阶段构建 | Multi-stage Build | 熟练 |
| .dockerignore | 排除文件 | 熟练 |
| 镜像优化 | 体积精简、构建缓存 | 理解 |
| 镜像仓库 | Harbor/Docker Hub/阿里云 | 熟练 |

#### 3.2.3 Dockerfile 指令

| 指令 | 说明 | 掌握要求 |
|------|------|----------|
| FROM | 指定基础镜像 | 熟练 |
| RUN | 执行命令 | 熟练 |
| CMD/ENTRYPOINT | 容器启动命令 | 熟练 |
| COPY/ADD | 复制文件 | 熟练 |
| WORKDIR | 设置工作目录 | 熟练 |
| ENV | 设置环境变量 | 熟练 |
| EXPOSE | 声明端口 | 熟练 |
| ARG | 构建参数 | 熟练 |
| VOLUME | 声明卷 | 熟练 |
| USER | 设置用户 | 理解 |
| ONBUILD | 触发指令 | 了解 |

#### 3.2.4 容器网络

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 网络模式 | bridge/host/none/container | 熟练 |
| 容器通信 | 容器间网络 | 熟练 |
| 端口映射 | -p 参数 | 熟练 |
| DNS 和服务发现 | 容器名解析 | 理解 |
| Docker Compose 网络 | 自定义网络 | 熟练 |

#### 3.2.5 数据管理

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 数据卷 | docker volume | 熟练 |
| 绑定挂载 | -v 宿主机路径 | 熟练 |
| tmpfs 挂载 | 内存文件系统 | 理解 |
| 数据卷容器 | --volumes-from | 了解 |
| 备份和恢复 | 卷数据迁移 | 理解 |

#### 3.2.6 资源限制

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 内存限制 | -m/--memory | 熟练 |
| CPU 限制 | --cpus/--cpuset | 熟练 |
| I/O 限制 | --device-read-bps | 理解 |
| 资源配额 | Docker Swarm | 理解 |

#### 3.2.7 Docker Compose

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| YAML 语法 | compose-file 版本 | 熟练 |
| 服务定义 | image/build/ports | 熟练 |
| 依赖关系 | depends_on | 熟练 |
| 环境变量 | env_file/environment | 熟练 |
| 网络配置 | networks | 熟练 |
| 卷配置 | volumes | 熟练 |
| 扩缩容 | docker-compose up --scale | 熟练 |

#### 3.2.8 安全实践

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 非 root 用户运行 | USER 指令 | 熟练 |
| 最小化基础镜像 | alpine/scratch | 理解 |
| 不使用 root 权限 | --privileged | 理解 |
| 敏感信息 | .env/secret | 熟练 |
| 镜像扫描 | Trivy/Snyk | 理解 |

---

### 3.3 Kubernetes 核心

#### 3.3.1 架构概览

| 组件 | 职责 | 掌握要求 |
|------|------|----------|
| kube-apiserver | API 服务、认证授权 | 理解 |
| etcd | 分布式键值存储 | 理解 |
| kube-scheduler | Pod 调度 | 理解 |
| kube-controller-manager | 控制器管理 | 理解 |
| kubelet | 节点代理 | 理解 |
| kube-proxy | 网络代理 | 理解 |
| Container Runtime | 容器运行时 (containerd) | 理解 |

#### 3.3.2 Workload 资源

| 资源对象 | 说明 | 掌握要求 |
|----------|------|----------|
| Pod | 最小调度单元 | 熟练 |
| ReplicaSet | 副本管理 | 熟练 |
| Deployment | 声明式更新 | 熟练 |
| StatefulSet | 有状态应用 | 熟练 |
| DaemonSet | 节点守护进程 | 熟练 |
| Job | 一次性任务 | 熟练 |
| CronJob | 定时任务 | 熟练 |

#### 3.3.3 Pod 详解

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| Pod 生命周期 | Pending/Running/Succeeded/Failed | 理解 |
| 容器探针 | livenessProbe/readinessProbe | 熟练 |
| 启动命令 | command/args | 熟练 |
| 环境变量 | env/envFrom | 熟练 |
| 资源配置 | requests/limits | 熟练 |
| 镜像拉取策略 | imagePullPolicy | 熟练 |
| 节点选择 | nodeSelector/nodeName | 熟练 |
| 污点和容忍 | tolerations/taints | 理解 |
| 亲和性/反亲和 | affinity/anti-affinity | 理解 |
| 初始化容器 | initContainers | 理解 |

#### 3.3.4 Service 与网络

| 资源对象 | 说明 | 掌握要求 |
|----------|------|----------|
| ClusterIP | 集群内部访问 | 熟练 |
| NodePort | 节点端口访问 | 熟练 |
| LoadBalancer | 云负载均衡 | 熟练 |
| ExternalName | DNS 别名 | 理解 |
| Headless Service | 无头服务 | 理解 |
| Ingress | HTTP/HTTPS 入口 | 熟练 |

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| DNS 原理 | CoreDNS | 理解 |
| Service 发现 | 环境变量/DNS | 理解 |
| 网络策略 | NetworkPolicy | 理解 |
| CNI 插件 | Calico/Flannel/Cilium | 理解 |

#### 3.3.5 存储管理

| 资源对象 | 说明 | 掌握要求 |
|----------|------|----------|
| PersistentVolume (PV) | 持久卷 | 熟练 |
| PersistentVolumeClaim (PVC) | 持久卷请求 | 熟练 |
| StorageClass | 存储类 | 熟练 |
| ConfigMap | 配置管理 | 熟练 |
| Secret | 敏感信息 | 熟练 |
| CSI | 容器存储接口 | 理解 |

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 静态 Provisioning | 手动创建 PV | 熟练 |
| 动态 Provisioning | StorageClass 自动 | 熟练 |
| 挂载类型 | emptyDir/hostPath/nfs/ceph | 理解 |
| 数据持久化 | 状态保存 | 熟练 |

#### 3.3.6 配置与密钥

| ConfigMap | Secret | 掌握要求 |
|-----------|--------|----------|
| 配置文件 | 证书密钥 | 熟练 |
| 环境变量 | TLS 证书 | 熟练 |
| 命令行参数 | Docker Registry 认证 | 熟练 |
| 挂载卷 | Opaque/generic | 熟练 |

#### 3.3.7 调度与调度器

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 资源请求/限制 | CPU/内存请求 | 熟练 |
| 调度流程 | 预选/优选/绑定 | 理解 |
| 优先级调度 | priorityClass | 理解 |
| 抢占调度 | Preemption | 了解 |
| 污点和容忍 | 节点排他 | 理解 |

#### 3.3.8 安全机制

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| RBAC | Role/ClusterRole/Binding | 熟练 |
| ServiceAccount | Pod 认证 | 熟练 |
| SecurityContext | 容器安全上下文 | 理解 |
| Pod Security Standards | 策略标准 | 理解 |
| NetworkPolicy | 网络隔离 | 理解 |
| 镜像安全 | 扫描/签名 | 理解 |

#### 3.3.9 伸缩机制

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| HPA | 水平 Pod 自动伸缩 | 熟练 |
| VPA | 垂直 Pod 自动伸缩 | 理解 |
| Cluster Autoscaler | 节点自动伸缩 | 理解 |
| KEDA | 基于事件的伸缩 | 了解 |

#### 3.3.10 升级与回滚

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 滚动更新 | RollingUpdate 策略 | 熟练 |
| 回滚 | kubectl rollout undo | 熟练 |
| 版本管理 | kubectl rollout history | 熟练 |
| 暂停/恢复 | rollout pause/resume | 理解 |
| 自定义探针 | 健康检查 | 熟练 |

---

### 3.4 Helm 包管理器

#### 3.4.1 核心概念

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| Chart | Helm 包格式 | 熟练 |
| Release | Chart 实例 | 理解 |
| Repository | Chart 仓库 | 熟练 |
| Template | 模板引擎 | 熟练 |
| Values | 配置值 | 熟练 |

#### 3.4.2 Chart 开发

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| Chart 结构 | Chart.yaml/values.yaml | 熟练 |
| 模板函数 | Helm templating | 熟练 |
| 流程控制 | if/else/range | 熟练 |
| 子模板 | partials/templates | 理解 |
| 命名模板 | define/include | 理解 |
| 钩子 | hooks | 理解 |
| 测试 | Chart 测试 | 理解 |

---

### 3.5 监控与可观测性

#### 3.5.1 Prometheus

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 数据模型 | Metric/Time Series/Label | 理解 |
| 指标类型 | Counter/Gauge/Histogram/Summary | 理解 |
| PromQL | 查询语言 | 熟练 |
| 抓取配置 | scrape_configs | 熟练 |
| 服务发现 | Kubernetes SD | 熟练 |
| Recording Rules | 预计算 | 理解 |
| Alerting Rules | 告警规则 | 熟练 |
| Pushgateway | 短期任务推送 | 了解 |

#### 3.5.2 Grafana

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 数据源配置 | Prometheus | 熟练 |
| 面板类型 | Graph/Table/Stat/Pie | 熟练 |
| Dashboard | 仪表盘 | 熟练 |
| 变量 | Template Variables | 熟练 |
| 告警规则 | Alerting | 熟练 |
| 通知渠道 | AlertManager | 熟练 |
| Explore | 查询探索 | 熟练 |

#### 3.5.3 AlertManager

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 告警配置 | routes/receivers | 熟练 |
| 抑制规则 | inhibit_rules | 理解 |
| 静默规则 | silence | 熟练 |
| 通知模板 | templating | 理解 |

#### 3.5.4 核心监控指标

| 类别 | 关键指标 | 掌握要求 |
|------|----------|----------|
| Node | CPU/内存/磁盘/网络 | 熟练 |
| Pod | CPU/内存/重启次数 | 熟练 |
| K8s | Deployment 状态/PVC 状态 | 熟练 |
| 应用 | 请求量/延迟/错误率 | 熟练 |
| 网络 | Ingress/Service 流量 | 理解 |

---

### 3.6 日志系统

#### 3.6.1 日志收集架构

| 组件 | 职责 | 掌握要求 |
|------|------|----------|
| 日志代理 | Fluent Bit/Fluentd/Filebeat | 熟练 |
| 日志聚合 | Elasticsearch | 理解 |
| 日志展示 | Kibana/Grafana Loki | 理解 |
| 日志存储 | Loki/Elasticsearch | 理解 |

#### 3.6.2 Kubernetes 日志

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 容器日志 | /var/log/containers | 理解 |
| 节点级日志 | kubelet 日志 | 理解 |
| 应用日志 | stdout/stderr | 熟练 |
| 结构化日志 | JSON 格式 | 熟练 |
| 日志聚合 | EFK/Loki Stack | 熟练 |

---

### 3.7 CI/CD 持续集成/持续部署

#### 3.7.1 GitLab CI

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| .gitlab-ci.yml | Pipeline 定义 | 熟练 |
| Stages | 阶段定义 | 熟练 |
| Jobs | 任务定义 | 熟练 |
| Variables | 环境变量 | 熟练 |
| Cache/Artifacts | 缓存/产物 | 熟练 |
| Runner | 执行器 | 理解 |
| Kubernetes Executor | K8s 执行器 | 理解 |
| DIND | Docker in Docker | 理解 |

#### 3.7.2 ArgoCD

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| GitOps 理念 | 声明式部署 | 理解 |
| Application CRD | 应用定义 | 熟练 |
| Sync 策略 | 自动/手动同步 | 熟练 |
| Rollback | 回滚 | 熟练 |
| 健康检查 | Health Check | 理解 |
| Image Updater | 镜像自动更新 | 理解 |

#### 3.7.3 其他 CI/CD 工具

| 工具 | 特点 | 掌握要求 |
|------|------|----------|
| Jenkins | 老牌、功能全面 | 了解 |
| Tekton | K8s 原生 CI/CD | 了解 |
| Flux | GitOps | 了解 |
| Spinnaker | 多云部署 | 了解 |

---

### 3.8 服务网格

#### 3.8.1 Istio

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 架构 | Control Plane/Data Plane | 理解 |
| Sidecar 注入 | 自动/手动 | 熟练 |
| VirtualService | 流量路由 | 熟练 |
| DestinationRule | 目标规则 | 熟练 |
| Gateway | 入口网关 | 熟练 |
| Bookinfo 示例 | 流量管理演示 | 熟练 |
| 熔断器 | Circuit Breaker | 理解 |
| 重试/超时 | Retry/Timeout | 理解 |
| 流量镜像 | Traffic Mirroring | 理解 |
| mTLS | 双向认证 | 理解 |
| Kiali | 可视化服务网格 | 理解 |

---

### 3.9 生产实践

#### 3.9.1 集群部署方案

| 方案 | 适用场景 | 掌握要求 |
|------|----------|----------|
| kubeadm | 生产级集群 | 熟练 |
| k3s | 轻量边缘 | 理解 |
| Minikube/Kind | 本地开发 | 熟练 |
| 云托管 (EKS/GKE/ACK) | 云上生产 | 熟练 |
| Rancher | 多集群管理 | 理解 |

#### 3.9.2 高可用架构

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| 控制面高可用 | 多 master 节点 | 理解 |
| etcd 高可用 | 3/5 节点集群 | 理解 |
| 负载均衡 | 入口高可用 | 理解 |
| 数据面高可用 | 应用多副本 | 熟练 |

#### 3.9.3 灾难恢复

| 知识点 | 掌握要求 | 深度 |
|--------|----------|------|
| etcd 备份 | 快照恢复 | 理解 |
| Velero | 集群备份恢复 | 理解 |
| 应用备份 | PVC 数据备份 | 理解 |
| 恢复演练 | DR 演练流程 | 了解 |

---

## 四、知识图谱

```
                            ┌─────────────────────┐
                            │   DevOps 知识体系     │
                            └──────────┬──────────┘
                                       │
         ┌─────────────────────────────┼─────────────────────────────┐
         │                             │                             │
         ▼                             ▼                             ▼
┌──────────────────┐         ┌──────────────────┐         ┌──────────────────┐
│  基础设施层       │         │    容器层         │         │   编排层          │
├──────────────────┤         ├──────────────────┤         ├──────────────────┤
│ Linux 系统管理    │         │ Docker 基础      │         │ Kubernetes 核心  │
│ Shell 脚本编程    │         │ Dockerfile       │         │ Workload 资源    │
│ 网络与安全        │         │ Docker Compose   │         │ Service 网络     │
│ SSH/系统服务      │         │ 镜像管理/仓库     │         │ 存储与配置       │
│ 磁盘与文件系统    │         │ 网络与数据管理    │         │ 安全与 RBAC      │
│ 软件包管理        │         │ 资源限制/安全    │         │ 调度与伸缩       │
└──────────────────┘         └──────────────────┘         └──────────────────┘
                                       │                             │
         ┌─────────────────────────────┼─────────────────────────────┤
         │                             │                             │
         ▼                             ▼                             ▼
┌──────────────────┐         ┌──────────────────┐         ┌──────────────────┐
│   观测层          │         │   应用层           │         │   交付层          │
├──────────────────┤         ├──────────────────┤         ├──────────────────┤
│ Prometheus 监控   │         │ Helm Chart 开发   │         │ GitLab CI/CD     │
│ Grafana 可视化   │         │ 应用配置管理      │         │ ArgoCD GitOps    │
│ AlertManager 告警 │         │ Secret 管理       │         │ Tekton CI/CD     │
│ 日志收集 (EFK)    │         │ 多环境管理        │         │ CI/CD 流水线设计  │
│ Kiali 服务网格   │         │ 升级与回滚策略    │         │ 镜像仓库管理      │
│ 链路追踪          │         │ 弹性伸缩 (HPA)   │         │ 蓝绿/金丝雀部署  │
└──────────────────┘         └──────────────────┘         └──────────────────┘
```

---

## 五、技术栈速查表

| 领域 | 推荐技术 | 说明 |
|------|----------|------|
| **容器运行时** | containerd / Docker | containerd 是 K8s 默认 |
| **容器编排** | Kubernetes (K8s) | 事实标准 |
| **K8s 发行版** | kubeadm / EKS / GKE / ACK | 按场景选择 |
| **镜像仓库** | Harbor /阿里云ACR / Docker Hub | 企业推荐 Harbor |
| **包管理** | Helm 3 | K8s 应用包管理标准 |
| **监控** | Prometheus + Grafana | 云原生监控事实标准 |
| **日志** | Loki + Grafana / EFK Stack | 推荐 Loki 轻量方案 |
| **CI/CD** | GitLab CI / ArgoCD | 推荐 GitOps 方案 |
| **服务网格** | Istio / Linkerd | 按需引入 |
| **存储** | Ceph / NFS / 云存储 CSI | 按存储需求选择 |
| **网络** | Calico / Flannel / Cilium | 生产推荐 Calico |
| **秘钥管理** | Vault / K8s Secret | 企业推荐 Vault |
| **多集群管理** | Rancher / kubefed | 多集群场景 |

---

## 六、核心技能自查清单

### 6.1 Docker 必备技能

- [ ] 能独立编写 Dockerfile 并优化镜像体积
- [ ] 掌握 Docker 网络模式和数据卷
- [ ] 能用 Docker Compose 编排多服务应用
- [ ] 能搭建私有镜像仓库并配置认证
- [ ] 了解 Docker 安全加固措施

### 6.2 Kubernetes 必备技能

- [ ] 能用 kubectl 操作所有常用资源
- [ ] 理解 Pod 调度机制（亲和性/污点/资源限制）
- [ ] 能配置 Service 和 Ingress 实现应用访问
- [ ] 能使用 ConfigMap/Secret 管理配置
- [ ] 能部署有状态应用（StatefulSet + PVC）
- [ ] 理解 RBAC 权限控制
- [ ] 能配置 HPA 实现自动伸缩
- [ ] 能进行滚动升级和回滚

### 6.3 运维必备技能

- [ ] 能部署生产级 K8s 集群（kubeadm）
- [ ] 能配置 Prometheus + Grafana 监控体系
- [ ] 能搭建 EFK/Loki 日志收集
- [ ] 能编写 Helm Chart 并发布到私有仓库
- [ ] 能设计 CI/CD 流水线
- [ ] 能处理集群常见故障

---

## 七、学习资源推荐

| 资源类型 | 推荐内容 |
|----------|----------|
| **书籍** | 《Kubernetes 权威指南》《Docker 容器与容器云》《Prometheus 监控实战》 |
| **官方文档** | kubernetes.io/docs、helm.sh/docs |
| **在线课程** | CKAD/CKA/CKS 认证课程 |
| **实践平台** | Killercoda（免费 K8s 练习环境）、Katacoda |
| **社区** | K8s Slack、掘金、云原生社区 |

---

*文档版本：v1.0 | DevOps 工程师完整学习体系 | 2026-07-09*
