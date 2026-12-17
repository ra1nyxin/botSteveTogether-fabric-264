<img src="docs/banner.svg" width="100%" alt="botSteveTogether" />

# botSteveTogether

在 Minecraft Java 单人世界里召唤史蒂夫伙伴，让他们收集物品、处理资源、守卫玩家和照料动物。

[![Build](https://img.shields.io/github/actions/workflow/status/ra1nyxin/botSteveTogether-fabric-264/build.yml?branch=main&style=flat-square&color=00aaaa)](https://github.com/ra1nyxin/botSteveTogether-fabric-264/actions/workflows/build.yml)
[![License](https://img.shields.io/github/license/ra1nyxin/botSteveTogether-fabric-264?style=flat-square&color=00aaaa)](LICENSE)
![Minecraft](https://img.shields.io/badge/Minecraft-26.4-55ffff?style=flat-square)
![Fabric](https://img.shields.io/badge/Fabric-0.20.1%2B-00aaaa?style=flat-square)
![Java](https://img.shields.io/badge/Java-25%2B-55ffff?style=flat-square)

## 安装

1. 安装 Minecraft Java 26.4、Fabric Loader 0.20.1 或更新版本，以及对应 26.4 的 Fabric API。
2. 将 `botstevetogether-fabric-26.4-*.jar` 放入游戏实例的 `mods` 目录。
3. 启动游戏并进入允许使用命令的单人世界。

模组需要 Java 25 或更高版本。请先移除同一实例中的旧版 botSteveTogether，避免重复加载。

## 命令

| 命令 | 作用 |
| --- | --- |
| `/botsteve spawn worker [数量]` | 在玩家身边生成工人史蒂夫。 |
| `/botsteve spawn defense [数量]` | 在玩家身边生成守卫史蒂夫。 |
| `/botsteve spawn animal [数量]` | 在玩家身边生成畜牧史蒂夫。 |
| `/botsteve delete allbot` | 删除所有维度中的本模组 bot，同时删除其随身物品。 |

删除命令也会使尚未加载的 bot 在其区块再次加载时消失。命令反馈使用 aqua 和 dark aqua 配色。

数量可省略，默认生成一个；批量生成支持 1–256 个。例如 `/botsteve spawn worker 10` 会尝试在玩家附近生成十个工人，并反馈实际生成数量。

## 伙伴行为

**工人**会寻找可到达的原木和矿物，并占用正在处理的目标，避免其他工人重复工作。砍伐目标仅包含橡木、云杉、白桦、丛林、金合欢、深色橡木、苍白橡木、红树和杨木的未去皮原木；樱花原木仍受保护。所有去皮原木、木头、木板、栅栏、楼梯和台阶都不会作为砍伐目标。不再检查原木下方的地面或周围树叶，因此建筑中的非樱花原木也可能成为工作目标。每批最多处理 256 块相连原木，水平偏移不超过 16 格、垂直偏移不超过 40 格；斧头优先，没斧头可以手砍。挖掘矿物需要合适的镐，工具用于战利品计算并消耗耐久。

**守卫**在玩家附近巡逻，并按现有守卫数量在可发现的敌对生物间分配目标，战斗中会重新平衡；近战时会尝试后撤和侧移。战斗优先于拾取和交付；脱离战斗后继续处理随身物品。**畜牧伙伴**使用物品喂食附近可繁殖或可加速成长的动物。食物使用后产生的容器会留在背包中；没有足够空间存放容器时会暂缓喂食。

所有伙伴都以奔跑状态移动，能携带物品、捡取可寻路到达的掉落物，并使用斧头、镐、剑和盔甲等装备。同类装备优先保留较合适的一件，比较时会考虑相应属性和附魔；畜牧伙伴还保留动物食物。路线不可达、区块未加载或目标状态变化时，伙伴会放弃当前目标并重新寻找。

## 物品交付

伙伴优先尝试把可交付物品放进附近的双箱。存入时先合并物品和组件都相同的已有物品堆，再使用空格；容器装不下的部分保留在伙伴身上。附近没有双箱时，伙伴会靠近所属玩家交付物品；玩家背包没有空间时继续携带。附近有双箱但无法打开或装满时也会保留余量。

工人以自身为中心搜索水平各 20 格、上下各 6 格的原木和矿物；拾取物品和喂食动物的搜索范围各扩展 24 格，守卫发现敌人的搜索范围扩展 48 格，双箱搜索范围为水平 16 格、上下 6 格。不同任务按可达路线长度选择，战斗和浮水优先于普通工作。

伙伴距离所属玩家超过 100 格，或玩家进入其他维度时，会尝试传送到玩家附近已加载的安全位置；如果附近暂时没有安全落点，会稍后重试。伙伴活动时会维持附近区块加载，普通寻路仍受地形及已加载区块限制。

## 工作原理

```mermaid
flowchart LR
    A[玩家命令] --> B[持久化伙伴实体]
    B --> C{任务调度}
    C -->|优先| D[浮水与回归]
    C -->|守卫| E[发现并攻击敌对生物]
    C -->|可达路线| F[拾取 砍树 挖矿 喂食]
    F --> G[伙伴背包]
    E --> G
    G --> H{附近有双箱}
    H -->|有| I[合并物品并存入双箱]
    H -->|无| J[靠近并交付玩家]
    I -->|空间不足| G
    J -->|背包满| G
```

世界中保存伙伴的职业、所属玩家、背包及删除代数。删除命令更新持久化代数，因此未加载区块里的旧伙伴再次进入游戏时也会被清除。

## 从源码构建

需要 JDK 25 或更高版本。Windows 下设置 `JAVA_HOME` 后执行：

```powershell
.\gradlew.bat build
```

Linux 或 macOS：

```sh
./gradlew build
```

Gradle Wrapper 默认将依赖和分发包缓存到项目的 `.gradle-home`；如已设置 `GRADLE_USER_HOME`，则使用该环境变量。构建输出位于 `build/libs/`。`check` 包含任务选择、箱子堆叠和树木底部条件的检查。

## 项目结构

| 路径 | 说明 |
| --- | --- |
| `src/main/java/rainyxin/botstevetogether/entity` | 伙伴实体、目标和树木检查。 |
| `src/main/java/rainyxin/botstevetogether/ai` | 普通任务的优先级及路线选择。 |
| `src/main/java/rainyxin/botstevetogether/inventory` | 保留余量的容器插入逻辑。 |
| `src/main/java/rainyxin/botstevetogether/client` | 史蒂夫外观、手持物和盔甲渲染。 |

## 许可证

[MIT License](LICENSE) · 作者：rainyxin
