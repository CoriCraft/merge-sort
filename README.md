# Java 并行归并排序实验

本项目是一个可复现实验，用来比较四种排序实现的性能：

- 顺序归并排序
- 基于 ForkJoin 的并行归并排序
- `Arrays.sort()`
- `Arrays.parallelSort()`

实验会在不同的数据规模、数据分布、线程数和并行阈值下运行，记录原始耗时、汇总结果，并生成 SVG 图表，方便分析并行化带来的收益和阈值选择的影响。

## 实验思路

实验流程分为四步：

1. 生成测试数据
   - `RANDOM`：随机数组
   - `NEARLY_SORTED`：接近有序的数组
   - `REVERSED`：完全逆序数组
2. 先做正确性验证
   - 所有实现都要和 `Arrays.sort()` 的结果一致
   - 如果校验失败，程序会直接停止
3. 进行性能测试
   - 对每个数据集做多次重复测量
   - 通过预热和截尾均值减少 JVM 抖动影响
4. 汇总和绘图
   - 输出原始 CSV
   - 生成汇总 CSV
   - 根据汇总数据输出 SVG 图表

## 项目结构

- `src/main/java/sort/`
  - 排序算法实现
- `src/main/java/data/`
  - 测试数据生成
- `src/main/java/bench/`
  - 正确性校验、基准测试、CSV 写入和统计汇总
- `scripts/plot_benchmark.py`
  - 根据汇总 CSV 生成 SVG 图
- `plots/`
  - 图表输出目录

## 环境要求

- Java 21
- Maven 3.9+
- Python 3.8+（用于生成 SVG 图表）

## 使用 Maven 构建

编译项目：

```bash
mvn -q -DskipTests compile
```

执行完整实验：

```bash
mvn -q -DskipTests compile exec:java
```

执行快速实验：

```bash
mvn -q -DskipTests compile exec:java -Dexec.args="--quick"
```

如果你想把构建和运行拆开，也可以先编译、再单独运行：

```bash
mvn -q -DskipTests compile
mvn -q exec:java
```

## 可选参数

`bench.BenchmarkRunner` 支持以下参数，用来缩小或调整实验矩阵：

- `--quick`
- `--sizes=10000,100000,1000000`
- `--threads=1,2,4,8,16`
- `--thresholds=1000,10000,50000`
- `--distributions=RANDOM,NEARLY_SORTED,REVERSED`
- `--warmup=7`
- `--repetitions=5`
- `--output=benchmark_results.csv`
- `--summary-output=benchmark_summary.csv`

示例：

```bash
mvn -q -DskipTests compile exec:java -Dexec.args="--sizes=10000,100000 --threads=1,2,4 --thresholds=1000,10000 --distributions=RANDOM,REVERSED --warmup=5 --repetitions=5"
```

## 输出文件

- `benchmark_results.csv`
  - 原始实验数据
  - 一行代表一次算法测量
  - 字段含义：
    - `Algorithm`：算法名称
    - `DataSize`：数组长度
    - `Distribution`：数据分布类型
    - `ThreadCount`：这次运行使用的线程数或并行配置
    - `Threshold`：并行归并排序的拆分阈值；顺序算法填 `0`
    - `ExecutionTime(ms)`：这次测量的耗时
- `benchmark_summary.csv`
  - 汇总后的结果
  - 一行代表某个 `DataSize + Distribution + ThreadCount + Threshold` 配置下的并行归并排序结果
  - 这类行的 `ThreadCount` 和 `Threshold` 是当前并行配置的自变量
  - 同一组 `DataSize + Distribution` 的三条基线耗时会被合并进来：
    - `Sequential(ms)`
    - `ArraysSort(ms)`
    - `ArraysParallelSort(ms)`
  - 这些值的来源分别是：
    - `Sequential(ms)`：顺序归并排序的耗时
    - `ArraysSort(ms)`：`Arrays.sort()` 的耗时
    - `ArraysParallelSort(ms)`：`Arrays.parallelSort()` 的耗时
  - 并行结果本身记录在：
    - `Parallel(ms)`
  - 这一列对应当前并行归并排序的实际运行时间
  - 两个加速比字段的定义是：
    - `SpeedupVsSequential = Sequential(ms) / Parallel(ms)`
    - `SpeedupVsArraysSort = ArraysSort(ms) / Parallel(ms)`
  - 这两个字段越大，说明并行版本相对对应基线越快
- `plots/*.svg`
  - 根据 `benchmark_summary.csv` 生成的 SVG 图表
  - 每个图都分成上下两块：
    - 上半部分：四条耗时曲线，分别对应 `Sequential(ms)`、`ArraysSort(ms)`、`ArraysParallelSort(ms)`、`Parallel(ms)`
    - 下半部分：两条加速比曲线，分别对应 `SpeedupVsSequential`、`SpeedupVsArraysSort`
  - `speedup_threads_*.svg`：横轴是 `ThreadCount`
  - `threshold_tuning_*.svg`：横轴是 `Threshold`
  - 图表标题和文件名都会带上 `Distribution`、`DataSize` 和配置参数，便于回查 CSV 行
  - 图中颜色与 CSV 字段的对应关系是固定的，默认顺序为：
    - 蓝色：`Sequential(ms)`
    - 橙色：`ArraysSort(ms)`
    - 绿色：`ArraysParallelSort(ms)`
    - 红色：`Parallel(ms)`
    - 紫色：`SpeedupVsSequential`
    - 青绿色：`SpeedupVsArraysSort`

## 字段字典

如果你想从结果回推实验条件，可以按下面这张“字段字典”看：

| 字段 | 含义 | 适用文件 |
| --- | --- | --- |
| `Algorithm` | 算法名称，区分顺序归并排序、ForkJoin 并行归并排序和 JDK 自带排序 | `benchmark_results.csv` |
| `DataSize` | 数组长度 | 两个 CSV 都有 |
| `Distribution` | 数据分布类型：`RANDOM`、`NEARLY_SORTED`、`REVERSED` | 两个 CSV 都有 |
| `ThreadCount` | 并行配置中的线程数；在基线行里只是占位值 | 两个 CSV 都有 |
| `Threshold` | 并行归并排序的递归拆分阈值；在基线行里是 `0` | 两个 CSV 都有 |
| `ExecutionTime(ms)` | 原始测量耗时 | `benchmark_results.csv` |
| `Sequential(ms)` | 同组基线中的顺序归并排序耗时 | `benchmark_summary.csv` |
| `ArraysSort(ms)` | 同组基线中的 `Arrays.sort()` 耗时 | `benchmark_summary.csv` |
| `ArraysParallelSort(ms)` | 同组基线中的 `Arrays.parallelSort()` 耗时 | `benchmark_summary.csv` |
| `Parallel(ms)` | 并行归并排序的实际耗时 | `benchmark_summary.csv` |
| `SpeedupVsSequential` | 相对顺序归并排序的加速比 | `benchmark_summary.csv` |
| `SpeedupVsArraysSort` | 相对 `Arrays.sort()` 的加速比 | `benchmark_summary.csv` |

## 绘图

在生成 `benchmark_summary.csv` 后执行：

```bash
python3 scripts/plot_benchmark.py --input benchmark_summary.csv --output-dir plots
```

脚本会读取汇总 CSV 的全部字段，并把它们分到两张面板中展示，所以图表不会只显示并行结果，而是同时展示基线、并行结果和两个 speedup。
读取方式可以直接按面板理解：

- 上半图回答“不同算法本身跑多快”
- 下半图回答“并行版本相对基线快多少”
- 线程图回答“线程数增加后结果如何变化”
- 阈值图回答“拆分阈值变化后结果如何变化”

也可以直接运行仓库中的流水线脚本：

```bash
./scripts/run_pipeline.sh
```

如果要执行快速版本：

```bash
./scripts/run_pipeline.sh quick
```

## 说明

- 程序会先运行正确性校验，再进行性能测试。
- 计时阶段会做重复测量，并使用截尾均值减少异常值影响。
- 并行归并排序中的 `threshold` 用来控制子任务拆分粒度，数值越小，拆分越细，任务调度开销也越高。
- 若要测试更大的数据规模，可能需要增加 JVM 堆内存，例如：

```bash
mvn -q -DskipTests compile exec:java -Dexec.jvmArgs="-Xmx2g"
```
