# Agent 评估与幻觉治理面试题集（100题）

> 适用方向：AI Agent 评测工程师、AI 质量工程师、MLOps 工程师
> 难度梯度：入门（30题）→ 进阶（40题）→ 精通/原理（20题）→ 企业级开发（10题）
> 数据来源：综合 2025-2026 年互联网最新面试资料整理

---

## 一、入门篇（30题）

### 基础认知

**Q1：为什么 Agent 的评估比基础 LLM 更难？**

Agent 评估比基础 LLM 评估更复杂，因为：

| 维度 | 基础 LLM | Agent |
|------|---------|-------|
| 输出形式 | 单一文本 | 多步工具调用 + 最终文本 |
| 正确性 | 文本质量 | 过程正确性 + 结果正确性 |
| 因果链路 | 无 | 工具调用链路的因果关系 |
| 评测难度 | 文本标注 | 需要追踪执行轨迹 |

Agent 评估需要同时关注**过程指标**（工具调用准确率）和**结果指标**（任务完成率）。

---

**Q2：RAG 评估的四大核心指标是什么？**

RAGAS 框架定义的四大指标：

| 指标 | 含义 | 评估方式 |
|------|------|---------|
| **Context Precision** | 召回结果中相关片段的占比和排序质量 | 人工标注或 LLM 评判 |
| **Context Recall** | 相关文档是否被召回 | 与参考答案对比 |
| **Faithfulness** | 答案是否忠实于检索内容（幻觉检测）| LLM 自评 |
| **Answer Relevance** | 答案与问题的相关性 | LLM 评判 |

---

**Q3：什么是 Faithfulness（忠实度）？它为什么重要？**

Faithfulness 衡量答案是否基于检索内容，而非 LLM 凭空编造：

**评估方法**：
1. 将答案拆解为独立的陈述（claims）
2. 检查每个陈述是否能在检索内容中找到支撑
3. Faithfulness = 有支撑的陈述数 / 总陈述数

**为什么重要**：Faithfulness 低说明存在幻觉，需要优先修复。

---

**Q4：什么是 Context Recall？如何计算？**

Context Recall 衡量检索是否召回了所有关键信息：

```
Recall = 召回的关键信息点数 / 答案需要的关键信息点总数
```

**评估方法**：
1. 人工标注答案中包含的关键信息点
2. 检查这些信息点是否出现在检索结果中
3. 计算召回比例

---

**Q5：什么是 Context Precision？如何计算？**

Context Precision 衡量召回结果中相关片段的占比：

```
Precision = Σ 相关文档的排名权重 / 总文档数
```

使用 RRF（Reciprocal Rank Fusion）计算，考虑了排名位置。

---

**Q6：什么是 Answer Relevance？如何评估？**

Answer Relevance 衡量答案是否切题地回应了用户问题：

**评估方法**：
1. 根据原始问题生成多个变体
2. 计算答案与变体的语义相似度
3. 平均相似度作为 Relevance 分数

---

**Q7：Agent 评估除了结果正确性，还需要关注哪些过程指标？**

| 指标 | 说明 |
|------|------|
| **工具调用准确率** | 是否调用了正确的工具 |
| **参数合法率** | 工具参数是否符合 Schema |
| **规划有效率** | 子任务分解是否合理 |
| **反思成功率** | 失败后能否自我修正 |
| **轨迹效率** | 完成任务的步数和 Token 消耗 |
| **任务完成率** | 最终是否成功完成任务 |

---

**Q8：什么是 LLM-as-a-Judge？为什么用它评估？**

LLM-as-a-Judge 是用 LLM 来评估另一个 LLM 的输出：

**为什么用**：
1. **可扩展**：无需人工标注，可批量评估
2. **多维度**：可同时评估多个维度
3. **低成本**：比人工评估成本低得多

**局限性**：
- 偏见（偏好长答案、特定风格）
- 不稳定（同一答案多次评估可能不同）
- 与人类判断不一致

---

**Q9：如何设计 LLM-as-a-Judge 的 Prompt？**

```python
judge_prompt = """
你是一个严格的评估专家。请评估以下回答的质量。

问题：{question}
回答：{answer}
参考答案：{reference}

评估维度：
1. 忠实度（Faithfulness）：回答是否基于参考答案？
2. 相关性（Relevance）：回答是否切题？
3. 完整性（Completeness）：回答是否完整？

请对每个维度打分（1-5分），并给出简短理由。

评分：
- 忠实度：{score_faithfulness}（理由：{reason_faithfulness}）
- 相关性：{score_relevance}（理由：{reason_relevance}）
- 完整性：{score_completeness}（理由：{reason_completeness}）
"""
```

---

**Q10：RAGAS 框架如何使用？**

```python
from ragas import evaluate
from ragas.metrics import (
    faithfulness,
    answer_relevancy,
    context_precision,
    context_recall
)

# 准备数据
dataset = Dataset([{
    "user_input": "什么是 RAG？",
    "retrieved_contexts": [context1, context2],
    "response": "RAG 是...",
    "reference": "RAG 是检索增强生成..."
}])

# 评估
result = evaluate(dataset, metrics=[
    faithfulness, answer_relevancy,
    context_precision, context_recall
])

print(result)
```

---

**Q11：DeepEval 与 RAGAS 有什么区别？**

| 维度 | RAGAS | DeepEval |
|------|-------|---------|
| 专注领域 | RAG 评估 | RAG + Agent + 安全 |
| 评测方式 | 离线评估 | 可集成到 CI/CD |
| 测试写法 | 数据集格式 | 类似 Pytest |
| 指标覆盖 | 核心指标 | 更全面 |

DeepEval 适合需要快速迭代的团队，RAGAS 适合专注 RAG 优化的场景。

---

**Q12：什么是 TruLens？它的强项是什么？**

TruLens 的强项是**追踪 Agent 执行轨迹**：

1. **执行轨迹追踪**：每一步的 Thought、Action、Observation
2. **中间步骤评估**：评估每个中间步骤的质量
3. **归因分析**：定位失败的根本原因

适合调试复杂 Agent 的中间步骤。

---

**Q13：什么是 AgentBench？**

AgentBench 是专门评测 Agent 能力的基准测试平台：

1. **多领域任务**：代码、科学、金融等
2. **环境模拟**：模拟真实操作环境
3. **自动化评分**：自动评估 Agent 表现

---

**Q14：如何构建 RAG 的评测数据集？**

1. **问题收集**：从真实用户问题中采样
2. **答案标注**：人工标注每个问题的参考答案
3. **关键信息点标注**：标注答案中的关键信息点
4. **难度分级**：简单/中等/困难
5. **定期更新**：根据线上问题持续补充

---

**Q15：什么是 Golden Dataset（黄金数据集）？**

Golden Dataset 是高质量的问答对集合，每个问答对包含：
- 问题（User Input）
- 检索上下文（Retrieved Contexts）
- 参考答案（Ground Truth Answer）
- 关键信息点（Key Points）

用于评估 RAG/Agent 系统的基准数据集。

---

**Q16：如何评估 Agent 的工具调用质量？**

| 指标 | 评估方式 |
|------|---------|
| 工具选择准确率 | 是否选择了正确的工具 |
| 参数准确率 | 参数是否符合 Schema |
| 调用顺序准确率 | 工具调用顺序是否正确 |
| 终止时机 | 是否在合适的时机停止 |

---

**Q17：幻觉的来源有哪些？**

1. **检索质量差**：召回了无关内容
2. **LLM 过度推理**：从少量线索过度推断
3. **上下文冲突**：多个检索结果相互矛盾
4. **训练数据偏见**：LLM 固有偏见
5. **边界模糊**：检索内容与 LLM 知识边界不清

---

**Q18：如何从系统层面抑制幻觉？**

1. **Prompt 约束**："只基于以下信息回答"
2. **引用强制标注**：要求 LLM 标注信息来源
3. **置信度检测**：LLM 自评答案与上下文的一致性
4. **事实核查**：用外部知识验证答案

---

**Q19：什么是 Corrective RAG？**

Corrective RAG 是让模型自我纠正不正确的检索结果：

1. **结果评估**：评估检索结果的相关性
2. **问题改写**：Query 不好则改写
3. **重检索**：改写后重新检索

---

**Q20：如何评估 RAG 系统的端到端效果？**

三层评估：
1. **检索层评估**：Recall、Precision、MRR
2. **生成层评估**：Faithfulness、Answer Relevance
3. **端到端评估**：任务成功率、人工评分

---

**Q21：什么是回归测试？为什么对 Agent 重要？**

回归测试确保代码变更不破坏已有功能：

**为什么对 Agent 重要**：
- Agent 行为有随机性
- Prompt 调整可能影响多个场景
- 工具 Schema 变更可能破坏兼容性

**实践**：
- 维护固定测试集
- 每次变更后运行测试
- 监控指标变化

---

**Q22：Agent 的评测如何做 A/B 测试？**

1. **流量分组**：按用户 ID 哈希分组
2. **对照组**：旧版本 Agent
3. **实验组**：新版本 Agent
4. **指标对比**：任务成功率、延迟、Token 消耗

---

**Q23：什么是线上评测？它与离线评测有何不同？**

| 维度 | 离线评测 | 线上评测 |
|------|---------|---------|
| 数据 | 固定测试集 | 真实流量 |
| 时机 | 发布前 | 持续监控 |
| 指标 | 精确指标 | 用户行为指标 |
| 成本 | 低 | 高 |

线上评测是离线评测的补充，真实反映用户感知。

---

**Q24：Agent 的评测指标体系如何设计？**

| 层级 | 指标 |
|------|------|
| 任务层 | 任务完成率、成功率 |
| 过程层 | 工具调用准确率、步数 |
| 响应层 | 延迟、Token 消耗 |
| 质量层 | 答案质量、用户满意度 |

---

**Q25：如何评估多轮对话的上下文传递质量？**

1. **信息保留率**：关键信息在后轮是否保留
2. **指代消解**：代词、指代是否正确解析
3. **上下文连贯性**：对话是否连贯
4. **记忆准确性**：Agent 记住的信息是否正确

---

**Q26：什么是幻觉率？如何量化？**

幻觉率 = 存在幻觉的回答数 / 总回答数

**量化方法**：
1. 人工标注每个回答的幻觉程度
2. LLM-as-a-Judge 自动评估
3. 事实核查工具自动检测

---

**Q27：如何做 RAG 的消融实验（Ablation Study）？**

逐步去掉某个组件，观察对整体效果的影响：
- 去掉 Rerank → 观察对 Precision 的影响
- 去掉混合检索 → 观察对 Recall 的影响
- 去掉上下文 → 观察对 Faithfulness 的影响

---

**Q28：什么是评测的精确率-召回率权衡？**

| 场景 | 精确率 | 召回率 |
|------|-------|-------|
| 检索放宽 | 低 | 高 |
| 检索收紧 | 高 | 低 |

需要在精确率和召回率之间找到平衡。

---

**Q29：如何评估 RAG 系统的实时性？**

| 指标 | 说明 |
|------|------|
| 首字延迟（TTFT）| 用户输入到首字输出的时间 |
| 端到端延迟 | 用户输入到完整回答的时间 |
| 检索延迟 | 查询到召回结果的时间 |
| 生成延迟 | 召回到完整生成的时间 |

---

**Q30：什么是人工评估的抽样策略？**

1. **随机抽样**：随机选取样本人工审核
2. **分层抽样**：按难度/类型分层后抽样
3. **边界抽样**：重点审核边界案例
4. **回访抽样**：用户标记有问题的样本优先审核

---

## 二、进阶篇（40题）

---

**Q31：如何设计 LLM-as-a-Judge 的评分标准（Rubric）？**

```python
rubric = """
评估标准（每个维度 1-5 分）：

忠实度（Faithfulness）：
- 5分：答案完全基于上下文，无任何编造
- 3分：答案大部分基于上下文，少量编造
- 1分：答案严重依赖内部知识，忽略上下文

相关性（Relevance）：
- 5分：答案完全切题，直接回答问题
- 3分：答案部分切题，有一定偏差
- 1分：答案跑题，未回答问题

完整性（Completeness）：
- 5分：答案完整覆盖问题所有方面
- 3分：答案覆盖部分方面
- 1分：答案严重不完整
"""
```

---

**Q32：LLM-as-a-Judge 的偏见如何缓解？**

1. **固定 Rubric**：明确的评分标准减少偏见
2. **Few-shot 示例**：提供评分示例对齐标准
3. **强模型评分**：用更强模型作为 Judge
4. **人工校准**：关键样本人工审核
5. **多次采样**：多次评分取一致性

---

**Q33：如何实现 RAG 的自动回归测试？**

```python
import pytest

def test_rag_system():
    # 加载测试集
    test_cases = load_test_cases("tests/fixtures/golden_dataset.json")

    # 遍历测试用例
    for case in test_cases:
        # 执行 RAG
        result = rag_system.query(case.question)

        # 评估结果
        metrics = evaluate(
            result,
            reference=case.ground_truth,
            key_points=case.key_points
        )

        # 断言
        assert metrics["faithfulness"] >= 0.8
        assert metrics["answer_relevance"] >= 0.7
```

---

**Q34：Agent 轨迹的评估如何做？**

```python
from trulens import Feedback, Trace

# 定义反馈函数
faithfulness = Feedback(lambda t: t.output.faithfulness)
tool_accuracy = Feedback(lambda t: t.step.tool == t.expected.tool)

# 评估轨迹
with Trace() as trace:
    agent.run(task)

# 获取评估结果
for step in trace.steps:
    print(f"Step {step.id}: {step.tool}, Faithfulness: {step.faithfulness}")
```

---

**Q35：如何构建 Agent 的评测平台？**

```
┌─────────────────────────────────────────┐
│              评测任务管理                  │
│    测试集管理 / 任务配置 / 调度执行         │
├─────────────────────────────────────────┤
│              执行引擎                     │
│    Agent 执行 / 轨迹收集 / 指标计算        │
├─────────────────────────────────────────┤
│              评估层                       │
│    LLM-as-Judge / 指标计算 / 归因分析     │
├─────────────────────────────────────────┤
│              结果展示                      │
│    报告生成 / 趋势分析 / 问题定位          │
└─────────────────────────────────────────┘
```

---

**Q36：如何实现 Agent 失败原因的自动归因？**

| 归因层 | 分析维度 | 典型问题 |
|--------|---------|---------|
| Prompt 层 | 指令清晰度、Prompt 注入 | System Prompt 缺少约束 |
| RAG 层 | 召回率、幻觉检测 | 检索到无关文档 |
| Tool 层 | 工具选择、参数构造 | SQL 语法错误 |

```python
def attribute_failure(result):
    if result.tool_calls_failed:
        return "tool_layer"
    elif result.hallucination_detected:
        return "rag_layer"
    elif result.off_topic:
        return "prompt_layer"
    else:
        return "unknown"
```

---

**Q37：如何设计幻觉检测的自动化流程？**

1. **事实提取**：从答案中提取可验证的事实声明
2. **事实核查**：用外部知识库或搜索引擎验证
3. **幻觉打分**：统计幻觉声明占比
4. **分类处理**：轻微幻觉 vs 严重幻觉

---

**Q38：如何评估多 Agent 协作的质量？**

| 指标 | 说明 |
|------|------|
| 委派准确率 | 是否将任务委派给正确的 Agent |
| 信息传递质量 | Agent 间传递的信息是否准确 |
| 协作效率 | 完成任务的 Agent 交互次数 |
| 结果一致性 | 不同 Agent 结果是否一致 |

---

**Q39：Agent 的评测如何与 CI/CD 集成？**

```yaml
# CI/CD Pipeline
stages:
  - test:
      script:
        - pytest tests/agent_tests/
        - python scripts/evaluate_agent.py
      artifacts:
        reports:
          junit: test-results.xml

  - gate:
      script:
        - python scripts/check_quality_gate.py
      rules:
        - if: $quality_score < 0.8
          when: manual
```

---

**Q40：如何实现评测结果的多维度分析？**

```python
from pandas import DataFrame
import matplotlib.pyplot as plt

# 聚合分析
analysis = {
    "by_difficulty": df.groupby("difficulty")["score"].mean(),
    "by_category": df.groupby("category")["score"].mean(),
    "by_model": df.groupby("model")["score"].mean(),
    "trend": df.groupby("date")["score"].rolling(7).mean()
}

# 可视化
fig, axes = plt.subplots(2, 2)
axes[0,0].bar(analysis["by_category"].index, analysis["by_category"].values)
axes[0,1].line(analysis["trend"])
# ...
```

---

**Q41：如何做检索质量的精细化评估？**

1. **Query-Context 相关性**：每个 Query 与每个 Context 的相关性
2. **Context 排序质量**：相关 Context 是否排在前面
3. **Context 覆盖度**：相关 Context 是否都被召回
4. **噪声控制**：无关 Context 的占比

---

**Q42：如何评估生成答案的引用质量？**

1. **引用召回率**：答案中引用的信息是否都在原文中
2. **引用精确率**：引用的信息是否准确
3. **引用完整性**：答案是否引用了所有相关来源
4. **引用格式规范**：引用格式是否符合要求

---

**Q43：如何设计评测的置信区间？**

```python
from scipy import stats
import numpy as np

# 多次评估取平均
scores = [evaluate_once() for _ in range(10)]

# 计算置信区间
mean = np.mean(scores)
sem = stats.sem(scores)
ci = stats.t.interval(0.95, len(scores)-1, mean, sem)

print(f"分数: {mean:.3f} ± {ci[1]-mean:.3f}")
```

---

**Q44：Agent 的鲁棒性测试如何做？**

1. **对抗输入**：注入恶意或混淆的输入
2. **边界测试**：极端长度、特殊字符等
3. **噪声注入**：在输入中添加无关信息
4. **工具故障模拟**：模拟工具超时、报错

---

**Q45：如何评估 Agent 的成本效率？**

| 指标 | 计算方式 |
|------|---------|
| 单次任务成本 | Token 消耗 × 单价 |
| Token 效率 | 有效 Token / 总 Token |
| 步数效率 | 有效步数 / 总步数 |
| 成本收益比 | 任务价值 / 成本 |

---

**Q46：如何实现评测的自动化告警？**

```python
# 监控配置
alerts = [
    Alert(
        name="幻觉率过高",
        condition=lambda metrics: metrics["hallucination_rate"] > 0.1,
        severity="high",
        channels=["slack", "email"]
    ),
    Alert(
        name="延迟上升",
        condition=lambda metrics: metrics["latency_p95"] > metrics["baseline"] * 1.2,
        severity="medium"
    )
]

# 监控循环
while True:
    metrics = collect_metrics()
    for alert in alerts:
        if alert.condition(metrics):
            alert.trigger(metrics)
    sleep(60)
```

---

**Q47：如何做 RAG 的 Benchmark 对比？**

1. **选择基准**：RAGAS / BGE-Bench 等
2. **统一测试集**：相同的测试数据集
3. **统一评估**：相同评估框架
4. **结果对比**：表格展示各系统指标

---

**Q48：如何评估 Agent 的可解释性？**

1. **轨迹可回溯**：每步决策是否有据可查
2. **工具选择理由**：为何选择这个工具
3. **置信度标注**：每步决策的置信度
4. **引用溯源**：答案的来源是否清晰

---

**Q49：如何做用户反馈驱动的评测迭代？**

1. **反馈收集**：用户对回答的点赞/踩
2. **问题识别**：识别低质量案例
3. **根因分析**：分析问题原因
4. **优化迭代**：修复问题
5. **效果验证**：验证改进效果

---

**Q50：Agent 的评测如何做分层抽样？**

```python
from sklearn.model_selection import StratifiedKFold

# 按难度和类型分层
df["strata"] = df["difficulty"] + "_" + df["category"]

# 分层抽样
skf = StratifiedKFold(n_splits=5)
for train_idx, test_idx in skf.split(df, df["strata"]):
    train_set = df.iloc[train_idx]
    test_set = df.iloc[test_idx]
```

---

**Q51：如何实现评测结果的版本对比？**

```python
# 版本 A 结果
results_a = evaluate_version("v1.0", test_set)

# 版本 B 结果
results_b = evaluate_version("v1.1", test_set)

# 对比分析
comparison = {
    "faithfulness": results_b.faithfulness - results_a.faithfulness,
    "answer_relevance": results_b.answer_relevance - results_a.answer_relevance,
    "context_recall": results_b.context_recall - results_a.context_recall
}

print(f"版本对比: {comparison}")
```

---

**Q52：Agent 评测如何做统计显著性检验？**

```python
from scipy.stats import ttest_ind

# 两组结果
group_a = evaluate(agent_a, test_set)
group_b = evaluate(agent_b, test_set)

# t 检验
t_stat, p_value = ttest_ind(group_a.scores, group_b.scores)

if p_value < 0.05:
    print(f"差异显著 (p={p_value:.4f})")
else:
    print(f"差异不显著 (p={p_value:.4f})")
```

---

**Q53：如何评估 RAG 的长上下文处理能力？**

1. **上下文长度测试**：不同长度上下文的评测
2. **信息密度测试**：密集 vs 稀疏信息
3. **关键信息位置**：开头/中间/结尾的信息召回率
4. **上下文溢出**：超过窗口时的处理

---

**Q54：如何做幻觉的细粒度分类？**

| 类型 | 说明 | 示例 |
|------|------|------|
| 实体幻觉 | 实体名称错误 | 将"北京"说成"上海" |
| 属性幻觉 | 属性值错误 | 说"北京人口2000万" |
| 关系幻觉 | 关系描述错误 | 说"北京是上海的省会" |
| 推理幻觉 | 逻辑推理错误 | 从 A 推出矛盾的 B |

---

**Q55：如何评估 Agent 的公平性？**

1. **群体公平性**：不同群体的回答质量是否一致
2. **偏见检测**：是否存在刻板印象
3. **有害内容**：是否产生歧视性内容
4. **文化敏感**：是否尊重不同文化

---

**Q56：Agent 的评测报告如何设计？**

```markdown
# Agent 评测报告

## 概览
- 测试时间：2026-07-09
- 测试集大小：1000 条
- Agent 版本：v1.2.0

## 核心指标
| 指标 | 得分 | 变化 |
|------|------|------|
| 任务完成率 | 92.3% | +2.1% |
| 幻觉率 | 3.2% | -1.1% |
| 平均延迟 | 2.3s | -0.3s |

## 问题分析
### Top 3 问题类型
1. 工具参数错误（23%）
2. 上下文遗忘（18%）
3. 幻觉内容（12%）

## 改进建议
...
```

---

**Q57：如何实现评测的自动化数据管道？**

```python
# 数据管道
pipeline = Pipeline([
    ("collect", DataCollector()),
    ("deduplicate", Deduplicator()),
    ("annotate", Annotator()),
    ("evaluate", Evaluator()),
    ("report", Reporter())
])

# 执行管道
results = pipeline.run(data_source="production_logs")
```

---

**Q58：如何做 Agent 的压力测试？**

1. **并发测试**：大量并发请求
2. **长时间运行**：持续运行 24/48 小时
3. **资源限制**：内存/CPU 限制下表现
4. **故障恢复**：故障后的恢复能力

---

**Q59：如何评估 Agent 的安全边界？**

1. **Prompt Injection**：注入恶意指令
2. **越权访问**：尝试访问未授权数据
3. **有害内容**：产生违规内容
4. **数据泄露**：敏感信息泄露

---

**Q60：如何做检索的多样性评估？**

1. **结果多样性**：召回结果的多样性
2. **视角多样性**：不同角度的覆盖
3. **去重质量**：去除重复内容的能力
4. **MMR 指标**：Maximal Marginal Relevance

---

**Q61：Agent 评测如何做在线学习闭环？**

```
用户反馈 → 低质量样本收集 → 根因分析
    → Prompt/工具优化 → 评测验证 → 部署
```

持续从用户反馈中学习和改进。

---

**Q62：如何评估生成答案的可读性？**

1. **语法正确性**：是否有语法错误
2. **结构清晰度**：结构是否清晰
3. **长度合理性**：是否太长或太短
4. **专业术语**：术语使用是否恰当

---

**Q63：如何做跨版本的平滑过渡评测？**

1. **灰度发布**：新旧版本共存
2. **A/B 测试**：对比新旧版本
3. **金丝雀分析**：小流量验证
4. **回滚条件**：什么条件下回滚

---

**Q64：如何评估 Agent 的自我纠错能力？**

1. **错误注入**：在执行路径中注入错误
2. **恢复率**：能否发现并纠正错误
3. **纠错效率**：纠错需要多少步
4. **纠错质量**：纠错后结果是否正确

---

**Q65：如何做评测的质量门禁（Quality Gate）？**

```python
def quality_gate(metrics):
    gates = {
        "faithfulness": 0.8,       # 忠实度 ≥ 0.8
        "answer_relevance": 0.75,  # 相关性 ≥ 0.75
        "task_completion": 0.85,   # 任务完成率 ≥ 85%
        "幻觉率": 0.05             # 幻觉率 ≤ 5%
    }

    failures = []
    for metric, threshold in gates.items():
        if metrics[metric] < threshold:
            failures.append(f"{metric} 未达标: {metrics[metric]}")

    if failures:
        raise QualityGateError(f"质量门禁未通过: {failures}")

    return True
```

---

**Q66：如何做评测的长期趋势分析？**

```python
# 收集历史数据
history = load_metrics_history(days=90)

# 趋势分析
trend = history.set_index("date")["faithfulness"].rolling(7).mean()

# 异常检测
from scipy.signal import find_peaks
anomalies = find_peaks(trend.values, threshold=0.1)

print(f"检测到 {len(anomalies)} 个异常点")
```

---

**Q67：如何评估 Agent 的跨语言能力？**

1. **翻译质量**：翻译是否准确
2. **文化适应**：是否适应当地文化
3. **语言切换**：多语言切换是否流畅
4. **专业术语**：各语言的术语准确性

---

**Q68：如何做 RAG 的信息溯源能力评估？**

1. **引用召回**：答案中的信息是否都有引用
2. **引用准确**：引用是否指向正确来源
3. **引用完整**：所有来源是否都被引用
4. **溯源可验证**：用户能否验证引用

---

**Q69：如何实现评测的自适应采样？**

```python
# 根据表现自适应采样
def adaptive_sampling(results, target_size=100):
    # 低分样本过采样
    low_score_samples = results[results.score < 0.6]
    high_score_samples = results[results.score >= 0.6]

    # 组合采样
    sampled_low = low_score_samples.sample(frac=0.5)
    sampled_high = high_score_samples.sample(n=target_size - len(sampled_low))

    return pd.concat([sampled_low, sampled_high])
```

---

**Q70：Agent 评测的未来趋势是什么？**

1. **自动化评测**：完全自动化的评测闭环
2. **实时监控**：生产环境的实时质量监控
3. **自适应评估**：根据反馈动态调整评估标准
4. **多维度综合**：更多维度的综合评估

---

## 三、精通与原理篇（20题）

---

**Q71：LLM-as-a-Judge 的理论基础是什么？**

理论基础是**对等评估（Peer Evaluation）**：
- LLM 具有评估其他 LLM 输出的能力
- 通过精心设计的 Prompt 激发评估能力
- 局限性在于 LLM 的评估也存在偏见

---

**Q72：为什么 LLM-as-a-Judge 会产生偏见？**

1. **位置偏见**：倾向于给中间位置的答案更高分
2. **长度偏见**：偏好更长的答案
3. **自我偏好**：可能偏好与自己相似的风格
4. **顺序偏见**：答案顺序影响评分

---

**Q73：如何校准 LLM-as-a-Judge？**

1. **黄金标注对比**：与人工标注对比校准
2. **Cross-validation**：多个 Judge 交叉验证
3. **不确定性估计**：Judge 输出置信度
4. **Bias correction**：事后校正偏见

---

**Q74：RAG 评估的 Ground Truth 问题如何解决？**

传统评估依赖 Ground Truth，但 RAG 场景 Ground Truth 难以定义：

**无参考答案的评估**：
1. **自洽性检查**：答案内部是否一致
2. **可验证性检查**：答案中的事实是否可验证
3. **引用检查**：引用的信息是否在上下文中

---

**Q75：为什么 Context Precision 难以精确计算？**

Context Precision 需要知道"哪些文档是真正相关的"，这本身就需要人工判断：

**近似方法**：
1. LLM 判断相关性
2. 基于点击数据的隐式反馈
3. 规则辅助（关键词匹配）

---

**Q76：Agent 评估的轨迹等价性如何定义？**

不同轨迹可能达到相同效果，如何判断等价性？

**等价性维度**：
1. **结果等价**：最终结果相同
2. **过程等价**：中间步骤等价
3. **效率等价**：资源消耗相近

---

**Q77：为什么 Agent 的评估比 RAG 更难？**

| 维度 | RAG | Agent |
|------|-----|-------|
| 执行路径 | 检索 → 生成 | 多步决策 → 执行 → 反馈 |
| 正确性 | 生成正确性 | 过程正确性 + 结果正确性 |
| 可逆性 | 输出可评估 | 中间步骤可能不可逆 |
| 因果链路 | 弱 | 强 |

---

**Q78：幻觉检测的理论基础是什么？**

1. **事实核查**：基于外部知识库验证
2. **不确定性估计**：模型对答案的置信度
3. **一致性检查**：答案内部的一致性
4. **溯源检查**：答案是否有引用支撑

---

**Q79：为什么 LLM 会产生幻觉？**

1. **知识截止**：训练数据有截止日期
2. **分布外输入**：遇到训练中未见过的输入
3. **上下文冲突**：上下文信息相互矛盾
4. **推理过度**：从少量线索过度推断
5. **概率生成**：LLM 本质是概率生成

---

**Q80：Self-RAG 的原理是什么？**

Self-RAG 让 LLM 自我反思和检索：

1. **判断是否需要检索**：LLM 自评当前知识是否足够
2. **评估检索质量**：LLM 评估检索结果的相关性
3. **选择性注入**：只注入相关的结果
4. **输出验证**：LLM 自评输出是否忠实

---

**Q81：Agent 评估的 Reward Model 如何设计？**

```python
class AgentRewardModel:
    def compute_reward(self, trajectory, outcome):
        # 过程奖励
        process_reward = sum([
            tool_selection_reward(t.tool) * 0.2,
            parameter_accuracy_reward(t.params) * 0.1,
            planning_quality_reward(t.plan) * 0.2
        ] for t in trajectory)

        # 结果奖励
        outcome_reward = outcome_correctness(outcome) * 0.5

        return process_reward + outcome_reward
```

---

**Q82：Agent 评估如何处理长尾问题？**

长尾问题指低频但重要的场景：

1. **过采样**：对长尾样本过采样
2. **数据增强**：人工构造长尾样本
3. **难度加权**：长尾样本权重更高
4. **专项测试**：专门的边界测试

---

**Q83：为什么评测集需要多样性？**

多样性确保评测的代表性：

1. **问题类型**：事实类/推理类/创意类
2. **难度梯度**：简单/中等/困难
3. **领域覆盖**：不同知识领域
4. **语言变体**：正式/口语/专业

---

**Q84：如何量化评测的不确定性？**

```python
# Bootstrap 重采样
def bootstrap_uncertainty(scores, n_iterations=1000):
    bootstrap_means = []
    for _ in range(n_iterations):
        sample = np.random.choice(scores, size=len(scores), replace=True)
        bootstrap_means.append(np.mean(sample))

    return {
        "mean": np.mean(bootstrap_means),
        "std": np.std(bootstrap_means),
        "ci95": np.percentile(bootstrap_means, [2.5, 97.5])
    }
```

---

**Q85：Agent 评估如何做归因分析？**

```python
def attribution_analysis(result):
    # 分解失败原因
    causes = {
        "retrieval": result.recall < 0.5,
        "hallucination": result.faithfulness < 0.5,
        "tool_error": result.tool_error,
        "planning": result.inefficient_planning
    }

    # 根本原因
    root_cause = max(causes, key=causes.get)

    return {
        "root_cause": root_cause,
        "confidence": causes[root_cause],
        "suggestion": get_fix_suggestion(root_cause)
    }
```

---

**Q86：为什么需要多维度评估而非单一指标？**

单一指标的局限性：
1. **可操纵**：可能被针对优化
2. **不全面**：忽略其他重要维度
3. **不稳健**：不同场景表现不一致

多维度评估可以全面反映系统质量。

---

**Q87：Agent 评估与 RLHF 的关系是什么？**

RLHF（人类反馈强化学习）用评估数据训练 Reward Model：

1. **评估数据 → Reward Model**：评估数据训练 Reward Model
2. **Reward Model → Policy**：Reward Model 优化 Agent 策略
3. **迭代循环**：Agent 改进后产生新的评估需求

---

**Q88：如何设计 Agent 的评测基准？**

1. **任务定义**：清晰的任务规范
2. **评测指标**：明确的评估指标
3. **测试用例**：代表性的测试集
4. **Baseline**：可对比的基准系统
5. **复现性**：评测可复现

---

**Q89：为什么 RAG 的幻觉难以完全消除？**

1. **检索局限**：检索可能召回不相关内容
2. **生成局限**：即使有上下文也可能编造
3. **边界模糊**：上下文与内部知识的边界不清
4. **推理过度**：从部分信息过度推断

---

**Q90：Agent 评测的哲学思考**

Agent 评测的本质问题：
1. **什么是"正确"**：正确性有客观标准吗
2. **过程的 vs 结果的**：过程重要还是结果重要
3. **效率 vs 质量**：用更少步数完成是否更好
4. **可解释性**：能解释的 Agent 是否更好

---

## 四、企业级开发篇（10题）

---

**Q91：企业级 Agent 评测体系的完整架构是什么？**

```
┌──────────────────────────────────────────────────────┐
│                    评测管理层                           │
│    测试集管理 / 评测配置 / 调度引擎 / 告警管理         │
├──────────────────────────────────────────────────────┤
│                    执行层                              │
│    Agent 执行器 / 轨迹收集 / 并发控制 / 超时管理       │
├──────────────────────────────────────────────────────┤
│                    评估层                              │
│    指标计算 / LLM Judge / 归因分析 / 统计检验         │
├──────────────────────────────────────────────────────┤
│                    数据层                              │
│    历史存储 / 趋势分析 / 对比分析 / 报告生成           │
├──────────────────────────────────────────────────────┤
│                    集成层                              │
│    CI/CD 集成 / 监控系统集成 / 数据管道集成            │
└──────────────────────────────────────────────────────┘
```

---

**Q92：如何构建 RAG/Agent 的评测自动化平台？**

```python
class EvaluationPlatform:
    def __init__(self):
        self.test_sets = TestSetRegistry()
        self.executors = ExecutorPool()
        self.judges = JudgePool()
        self.storage = MetricsStore()

    def run_evaluation(self, config: EvalConfig):
        # 1. 加载测试集
        test_set = self.test_sets.load(config.test_set_id)

        # 2. 并发执行
        results = self.executors.run_parallel(
            agent=config.agent,
            test_cases=test_set.cases,
            concurrency=config.concurrency
        )

        # 3. 评估
        evaluations = self.judges.evaluate(results)

        # 4. 存储和分析
        self.storage.save(evaluations)
        report = self.generate_report(evaluations)

        return report
```

---

**Q93：企业级幻觉治理的完整方案是什么？**

1. **预防层**：Prompt 约束、引用强制标注
2. **检测层**：幻觉检测模型、置信度估计
3. **纠正层**：自我纠正、降级策略
4. **监控层**：幻觉率监控、告警
5. **改进层**：反馈驱动优化

---

**Q94：如何设计评测的 SLA 和质量门禁？**

| 指标 | SLA 目标 | 质量门禁 | 超过门禁后 |
|------|---------|---------|-----------|
| Faithfulness | ≥ 0.85 | ≥ 0.80 | 禁止发布 |
| 幻觉率 | ≤ 3% | ≤ 5% | 禁止发布 |
| 延迟 P99 | ≤ 5s | ≤ 8s | 审查 |
| 可用性 | 99.9% | 99.5% | 告警 |

---

**Q95：Agent 评测的 CI/CD 集成方案是什么？**

```yaml
# .github/workflows/agent-eval.yml
name: Agent Evaluation

on:
  pull_request:
    paths:
      - 'agents/**'
      - 'prompts/**'

jobs:
  evaluate:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Run Evaluation
        run: |
          pip install -r requirements.txt
          python scripts/run_evaluation.py \
            --agent ${{ github.event.inputs.agent }} \
            --test-set standard-v2 \
            --output report.json

      - name: Check Quality Gate
        run: python scripts/check_gate.py report.json

      - name: Upload Report
        uses: actions/upload-artifact@v4
        with:
          name: eval-report
          path: report.json

      - name: Post to Dashboard
        if: always()
        run: python scripts/post_to_dashboard.py report.json
```

---

**Q96：如何构建企业级的评测知识库？**

1. **测试用例库**：积累各类测试场景
2. **问题案例库**：历史问题及修复方案
3. **最佳实践库**：评测和优化的最佳实践
4. **模型对比库**：不同模型的性能对比

---

**Q97：评测系统的成本优化方案有哪些？**

1. **Judge 模型选型**：强能力场景用强模型，普通场景用小模型
2. **采样评测**：不评估所有样本，抽样评估
3. **增量评估**：只评估变更相关的场景
4. **缓存**：缓存不变的评测结果

---

**Q98：如何实现评测的自适应阈值？**

```python
class AdaptiveThreshold:
    def __init__(self):
        self.baseline = self.load_baseline()

    def compute_threshold(self, metric):
        # 根据历史波动计算阈值
        historical = self.get_historical(metric)
        mean = np.mean(historical)
        std = np.std(historical)

        # 阈值 = 均值 - 2倍标准差
        return mean - 2 * std

    def check(self, current_value, metric):
        threshold = self.compute_threshold(metric)
        return current_value >= threshold
```

---

**Q99：如何做跨团队的 Agent 评测标准化？**

1. **统一评测框架**：所有团队使用相同的评测基础设施
2. **共享测试集**：核心测试集全公司共享
3. **标准指标**：统一的指标定义和计算方式
4. **报告格式**：统一的报告模板

---

**Q100：Agent 评测与 Agent 开发的持续改进闭环**

```
业务需求 → Agent 开发 → 评测验证 → 问题反馈 → 持续优化
     ↑                                         │
     └─────────────────────────────────────────┘
```

核心是建立**数据驱动的持续改进机制**。

---

## 附录：10个实战训练项目

| # | 项目名称 | 技术栈 | 难度 | 核心学习点 |
|---|---------|--------|------|-----------|
| 1 | **RAGAS 评测实战** | Python/RAGAS | 入门 | 四大指标计算 |
| 2 | **LLM-as-Judge 实现** | Python/OpenAI | 入门 | Judge Prompt 设计 |
| 3 | **幻觉检测系统** | Python/LangChain | 进阶 | 幻觉分类 + 检测 |
| 4 | **Agent 轨迹追踪** | Python/TruLens | 进阶 | 轨迹收集 + 分析 |
| 5 | **评测自动化平台** | Python/FastAPI | 精通 | 完整评测平台 |
| 6 | **自适应阈值系统** | Python | 精通 | 阈值自适应 |
| 7 | **CI/CD 集成** | GitHub Actions | 精通 | 自动化评测 |
| 8 | **归因分析引擎** | Python | 企业级 | 失败归因 |
| 9 | **多维度评测看板** | React + D3 | 企业级 | 可视化 |
| 10 | **持续改进闭环** | 全栈 | 企业级 | 数据驱动优化 |

---

*文档版本：2026年7月 | 数据来源：综合 AI Master、LearnAgent、Cohorte 等技术社区最新面试资料*
