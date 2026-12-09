# 更新记录

## 1.0.0-rc.6+mc26.2

### 高危缺陷修复

- 修复中子态素压缩机配方遗漏 `getType()` 重写，防止在极限工作台用单个方块直接合成奇点；极限无序与压缩机配方改用二分图匹配，并恢复 JSON 奇点组件 ID 校验。
- 修复极限工作台与中子态素压缩机存档覆盖同一 `"Items"` 键导致重载后吞物/刷物的问题（改用 `Matrix` / `Result` 独立子节点并兼容旧存档）。
- 修复无尽箱子与物质团簇（`ClusterContainerContents`）使用原版 99 上限与 0~255 槽位编码导致 >99 堆叠及 256~299 号槽位在存档重载后丢失的问题。
- 修复破坏中子态素收集器与压缩机时不掉落内部物品的问题（迁移至 `BlockEntity.preRemoveSideEffects`）。
- 修复无尽箱子菜单交互：恢复 `clicked()` / `quickMoveStack()` 64 个取出/交换/丢弃限制与 `long` 溢出防护，使 `maxStackSize` 配置生效。
- 修复 `fabric.mod.json` 未将 `avaritia.client.mixins.json` 限定为 `client` 环境导致的专用服务端加载风险。
- 补全寰宇支配之剑 `AttackEntityCallback` 攻击逻辑（可穿透无尽护甲造成 4 点真伤、秒杀末影龙部件与无敌/非生物实体）。
- 修复天堂陨落长弓松手时执行原版 `releaseUsing` 消耗并射出普通箭的问题。

### 玩法移植补全与适配修复

- 补全无尽靴子 SANIC 移动加速与高跳能力、无尽胸甲清除插箭、创造模式飞行速度正确还原、步高恢复至 26.2 默认值 `0.6` 及玩家断线状态清理。
- 补全无尽箱子自动化：实现 `Container` 与 Fabric Transfer API `ItemStorage.SIDED`（支持大堆叠存储）。
- 补全 `#avaritia:immortal` 掉落物无敌与 `#avaritia:fast_pickup` 快速拾取、物质团簇拾取自动合并与 Shift 查看内容、世界崩解之镐时运 X、无尽弓/护甲可附魔标签、无尽斧/锄 5 倍挖掘速度与极限工作台空容器返还。
- 接入动态 JSON 奇点数据包重载监听器（`SingularityManager`）与同步包（`PacketSingularitySync`），新增服务端配置同步包（`PacketConfigSync`）并修复配置 `NaN` 校验。
- 修复无尽斧 `BlockSwappers` 客户端跨线程修改与停服残留、无尽箭命中分支反转/伤害持久化、黑洞除零 `NaN` 与空气掉落、末影珍珠假玩家强转。
- 修复 JEI 压缩机数量文本错位截断、进度根背景贴图路径（26.2 格式）、4 个容器界面背景与进度条绘制顺序、支配剑在 JEI 等非玩家语境下的彩虹伤害提示及配置页保存失败无法退出的问题。
- 渲染与兼容改进：为 `core/entity` 管线补齐 `Lighting` UBO（适配 26.2 Vulkan 校验）、规避 `cosmic.fsh` 的 `pow(0, 0)` 未定义行为、补齐 `WING_GLOW_IRIS` 偏移、为 Iris Mixin 添加 `require = 0`、修复 `AvaritiaShaders` Uniform 去重失效与低特效模式下无尽奇点变色停滞。
- 扩充 `PortGameplayTest` 实机回归断言，覆盖上述存档、配方、掉落、Transfer API、装备与奇点逻辑；清理遗留无用文件。

## 1.0.0-rc.5+mc26.2

- 修复局域网客机无法在 JEI 中查看极限工作台和中子态素压缩机配方的问题，客户端改为读取服务端同步的配方。
- 恢复超级煲的生命恢复 II 和寰宇肉丸的力量 II 效果，均持续 5 分钟。

## 1.0.0-rc.4+mc26.2

- 适配 Minecraft 26.2 的反向深度，修复创造栏物品被光晕压暗、无尽护甲星空遮住甲壳及头盔彩虹溢出的问题。不修改装备数值或玩法。

## 1.0.0-rc.3+mc26.2

- 独立构建 Minecraft 26.2 Fabric 版，保留 `avaritia` 模组 ID、注册 ID 和资源命名空间。
- 适配 26.2 的分阶段渲染、HUD、配置界面和进度实体谓词；更新 JEI 与 Mod Menu 编译依赖。
- 增加临时世界回归测试，覆盖无尽装备、显示设置、压缩机与进度加载。

## 1.0.0-rc.3

- 修复生存模式下武器、工具继续损耗耐久的问题：无尽装备及炽焰之啄颅剑注册原生 UNBREAKABLE 组件，旧物品残留损伤不再显示耐久条，普通装备不受影响。
- 新增可选 Mod Menu 配置入口和中英文客户端显示界面，无需 Cloth Config。
- 新增物品星空、盔甲星空、盔甲彩虹与发光、背包光晕及脉动开关，支持一键低特效、恢复默认和立即应用；仅影响本机显示，保留装备能力及基础模型。
- 配置单独保存至 `config/avaritia-client.properties`；Mod Menu 仅为编译依赖，不捆绑、不强制安装。

## 1.0.0-rc.2

- 将已集成的修复版以独立内部版本发布，正式 JAR 的 `fabric.mod.json` 版本为 `1.0.0-rc.2`。
- 包含中子态素收集器下方漏斗输出、头盔彩虹范围、持剑及穿甲持续掉帧，以及 Iris 光影特效与缓冲生命周期崩溃修复。
- 同步安装、构建及发布文档中的版本与附件名称；修复实现不变。

## 1.0.0-rc

首个面向发布的 Minecraft 26.1.2 Fabric 候选版本，移植作者为 **xiaowen**，保留 Aqua3 / AvaritiaNeo 署名与 MIT 许可证。此前开发构建中的 1.3.1 / renderfix 文件名属于调试阶段，不代表本项目的正式发布顺序。

### 内容与修复

- 修复中子态素收集器无法被下方漏斗抽取：暴露原版 WorldlyContainer 输出槽，保持自动化只出不进，GUI 与存档仍使用同一份 result 库存。
- 修复头盔顶部、侧面及边框的彩虹外溢：GLINT 混合不按源 alpha 隐藏 RGB，彩虹管线增加 ALPHA_CUTOUT，透明纹理不再参与绘制；保留原始眼纹资源。
- 修复持剑和穿甲时持续创建 cosmic RenderType 导致提交缓存与空缓冲刷新开销随帧数累积：按管线维护可复用类型池，同帧按完整参数分离、合并相同参数，呈现完成后才回收帧槽位；不降低星空层数或关闭光影。

- 修复首版 Iris 兼容补丁在缓冲提前回收时发生的 `IrisEffectQueue.flush: Buffer is no longer valid` 崩溃：独立缓存顶点及排序索引，补齐原网格与快照的释放路径；新增可确定复现的生命周期测试，并回归 ImmediatelyFast 等优化组件及 Complementary/Euphoria 光影。

- 修复 Iris/Photon 光影下剑身星空与盔甲彩虹覆盖层消失：适配合成时序、目标缓冲与手持/贴面深度，保留原生 GLSL 和无光影路径；新增真实渲染与图像回归。

- 完成 cosmic、halo、奇点、无尽护甲/翅膀、箱子及物品渲染移植；修复护甲错位/闪烁、奇点背景和支配剑显示问题。
- 修复 Fresh Animations: Player Extension 动画下无尽护甲特效错位：同步玩家根节点的位移、旋转和缩放，保留四肢缩放及延迟绘制快照，翅膀按根节点和躯干共同变换。
- 恢复 JEI 背景渐变、槽位凹槽和压缩机两侧预览。
- 恢复终极物品名称、彩虹伤害提示及啄颅剑骷髅头掉落。
- 修复镐铲双向形态切换、特殊形态挖掘和击飞。

### 发布整理

- 版本统一为 `1.0.0-rc`，作者为 `xiaowen`。
- 项目与构建产物统一为 `avaritianeo-port-fabric`，显示名称为 AvaritiaNeo Port (Fabric)；模组 ID、Java 包名及资源命名空间不变。
- 有效回归测试迁出主项目；普通 GitHub 源码 checkout 可独立构建，新增干净源码 ZIP 和 SHA-256 发布清单。
- JEI API 改为 Maven compile-only 依赖，不捆绑本地依赖 JAR。
- 移除旧日志、开发快照、一次性迁移/诊断脚本与旧构建包，保留有效回归测试。
- 更新安装、构建、验证、GitHub 发布说明和忽略规则。

### 兼容性

此版本为 RC。已对 FA+Player 1.1、JustExpressions 1.2.1、EMF 3.3.12、ETF 7.2.7、EMF Compat Core 2.3.2、Touch n Motion 1.0.4、Sodium 0.8.12 和 3D Skin Layers 1.11.4 的指定组合运行护甲动画回归；另通过 Iris 1.11.4、Sodium 0.9.2、Photon v1.3b 与上述动画组件的光影图像回归。JEI 自动测试使用 API 适配器；其他光影包、动画模组及整合包组合尚未全面验证。行为差异及验证边界见 `RENDER_PORT.md`。
