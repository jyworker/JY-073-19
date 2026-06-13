# 代码行数变化趋势图与热力图

> **Workspace:** /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19

---

**User**

在现有的统计模块（StatDialog）中增加代码行数变化趋势图：按时间展示新增/删除行数曲线，支持按文件类型、目录、作者维度筛选，集成代码行数热力图（按文件/目录的变更频率）。

**Assistant**

我来帮你在统计模块中增加代码行数变化趋势图和热力图功能。首先让我了解一下现有的代码结构。

### Relevant Code Snippets
1. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/dialog/StatDialog.java:L1-L200
  — 找到StatDialog类的定义和实现，这是统计模块的主要对话框类。

2. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/dialog/StatDialog.java:L200-L400
  — 继续阅读StatDialog类的实现，包含了统计功能的具体逻辑。

3. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/dialog/StatDialog.java:L400-L600
  — 继续阅读StatDialog类的剩余部分，包括UI组件和事件处理逻辑。


### Relevant Code Snippets
1. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/ui/DiffViewerWindow.java:L1-L100
  — 该文件包含了与diff查看器相关的代码，处理文件差异的显示逻辑，与"diff"、"lines"、"add"、"delete"等关键词相关。

2. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/ui/FileViewerWindow.java:L1-L100
  — 文件查看器实现，处理文件内容展示和行数相关的操作，与"lines"、"新增"、"删除"相关。

3. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/service/GitRepoService.java:L1-L100
  — Git仓库服务类，包含了与Git操作相关的实现，如blame、diff等，与题目中搜索的关键字密切相关。

4. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/ui/WorkingCopyPanel.java:L1-L100
  — 工作区面板，处理文件的修改、新增、删除等操作，包含与文件行数和变更相关的逻辑。

5. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/ui/DiffOverviewPanel.java:L1-L100
  — 差异概览面板，显示文件差异的总体情况，包含对新增、删除行数的统计与展示。

6. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/ui/BranchDiffWindow.java:L1-L100
  — 分支差异窗口，处理分支间的差异比较，与diff、lines、add、delete相关。

7. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/ui/CommitDetailPanel.java:L1-L100
  — 提交详情面板，展示特定提交中的文件变更信息，包含新增、删除行数统计。

8. /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/ui/CompareFilesDialog.java:L1-L100
  — 文件比较对话框，用于比较两个文件的差异，处理新增、删除行数的显示与计算。

现在我对项目结构有了清晰的了解。让我创建详细的实施计划。


好的，我来开始实现。首先，让我查看一下项目的构建配置和一些额外的上下文。



现在让我开始实现。首先扩展 ScmStat 数据模型，增加趋势统计和热力图所需的数据结构。



现在让我查看 GitRepoService 中与 diff 统计相关的更多代码，以了解如何计算新增/删除行数。





现在让我查看 GitRepoService 的开头部分，了解 import 结构，然后添加新的统计方法。





现在让我在 GitRepoService 中添加新的统计方法。我将在类的末尾前添加这些方法。







现在让我创建代码行数变化趋势图组件 LineTrendChartPanel。











现在创建热力图组件 HeatmapPanel。











现在让我扩展 StatDialog，整合所有新功能，包括筛选面板和新的图表标签页。

让我先查看完整的 StatDialog 结构，然后进行修改。












现在让我验证代码是否能够编译通过。






有一个编译错误，缺少 `AffineTransform` 的导入。让我修复它。








现在再次编译验证。







编译成功！让我更新任务列表并总结完成的工作。








所有功能已实现并编译通过！下面是完成的工作总结：

## 完成的功能

### 1. 数据模型扩展 - [ScmStat.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/data/ScmStat.java)

新增字段和内部类：
- `addedLines` / `deletedLines` - 按作者的新增/删除行数
- `fileTypeStats` - 按文件类型统计（`FileTypeStat` 内部类）
- `dirStats` - 按目录统计（`DirStat` 内部类）
- `fileChangeFrequency` - 文件变更频率（用于热力图）

### 2. 服务层统计方法 - [GitRepoService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/service/GitRepoService.java#L3601-L3766)

- `computeLineTrendStats()` - 计算每月代码行数变化趋势
- `computeHeatmapStats()` - 计算热力图数据
- `accumulateCommitStats()` - 累加单个提交的 diff 统计（新增/删除行数、按文件类型/目录聚合）

### 3. 代码行数趋势图 - [LineTrendChartPanel.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/ui/stat/LineTrendChartPanel.java)

- 按时间展示新增（绿色）、删除（红色）、净变化（蓝色）三条曲线
- 填充区域 + 折线图组合展示
- 鼠标悬停显示具体数值
- 旋转的 X 轴日期标签

### 4. 代码热力图 - [HeatmapPanel.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/ui/stat/HeatmapPanel.java)

- 按文件 / 按目录两种模式切换
- 颜色深浅表示变更频率
- 按变更频率排序展示
- 鼠标悬停显示详情
- 底部色阶图例

### 5. 统计对话框重构 - [StatDialog.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-19/src/main/java/com/az/gitember/dialog/StatDialog.java)

- **筛选面板**：作者、文件类型、目录三个维度下拉筛选
- **标签页布局**：
  - Overview（原有饼图 + 表格 + 月度柱状图）
  - Line Trend（新增行数趋势图）
  - Heatmap（变更频率热力图）
- 自动从统计数据中提取筛选选项

---

