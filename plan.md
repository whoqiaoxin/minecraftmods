### **Fabric Mod 开发详细规格文档 (For Minecraft 1.21)**

**模组ID：** `hardcore_tree_overhaul` (建议，可修改)
**模组名称：** 硬核林业与工艺大修
**Minecraft 版本：** **1.21**
**Fabric Loader 版本：** **0.18.3+**
**Fabric API：** 必需。将使用 `fabric-events-interaction-v1`, `fabric-data-generation-api-v1` 等模块。

#### **核心实现策略 (针对 1.21)**

1.  **Mixin (核心修改)：** 用于修改基础游戏规则（全局挖掘速度、玩家攻击伤害、物品属性）。
2.  **服务器侧事件监听：** 使用 Fabric API 的 `BlockBreakCallback` 和 `UseBlockCallback` 来处理所有与方块交互相关的复杂逻辑（概率掉落、方块替换、右键去皮）。**这是1.21事件系统的最佳实践。**
3.  **数据生成 (Data Generation)：** 强烈推荐使用 Fabric 的 `Datagen` 系统来生成所有配方、战利品表、物品标签和进度。这能确保JSON文件的正确性，并便于维护。
4.  **战利品表 (Loot Tables)：** 所有概率性掉落（原木、矿石）都应通过**修改战利品表**来实现，这是最原生、最强大的方式。
5.  **配方 (Recipes)：** 所有合成配方的修改和新增都通过数据生成完成。
6.  **标签 (Tags)：** 充分利用原版标签系统来定义“原木”、“石头类”、“矿石”等分组，确保与未来版本及其他模组的兼容性。

---

### **一、 核心游戏规则修改 (Mixin)**

#### **Mixin 1: 全局挖掘速度**
*   **目标类：** `ServerPlayer` 或 `ServerPlayerGameMode`
*   **方法：** 修改 `getDestroySpeed` 或相关计算挖掘速度的方法。
*   **逻辑：** 在最终返回的挖掘速度上乘以全局系数 **`0.5`**。

#### **Mixin 2: 玩家徒手攻击伤害**
*   **目标类：** `Player`
*   **方法：** `getAttackDamage` 或攻击伤害计算相关方法。
*   **逻辑：** 当玩家主手和副手均为空时，将基础攻击伤害设置为 **`0.1`**。

#### **Mixin 3: 燧石属性**
*   **目标类：** `Item`
*   **目标对象：** `Items.FLINT`
*   **逻辑：**
    *   重写 `getMaxDamage` 方法，返回 `0`。
    *   重写 `getMiningSpeedMultiplier` 方法，当检查工具对 `#minecraft:mineable/axe` 标签有效时，返回 `木斧基础速度 * 0.2`。

---

### **二、 方块交互逻辑 (事件监听 + 战利品表)**

#### **逻辑 1: 原木/去皮原木的挖掘 (`BlockBreakCallback`)**
*   **监听目标：** 所有 `#minecraft:logs` 标签下的方块。
*   **流程：**
    1.  检查玩家使用的物品。
    2.  **如果物品具有 `silktouch` 附魔：** 取消事件，**不执行任何额外逻辑**，让原版精准采集机制生效（100%掉落方块本身）。
    3.  **如果物品有效（即其 `#minecraft:tools` 标签中包含 `minecraft:mineable/axe` 规则）：**
        *   取消原版掉落。
        *   根据预设概率，通过 `LootTable` 系统生成自定义掉落物并给予玩家。
        *   **（关键）** 这个概率掉落逻辑应通过**完全重写原木方块的战利品表**来实现，而不是在事件中硬编码。事件仅用于判断工具有效性并取消原版掉落。
    4.  **如果物品无效（包括空手）：** 取消事件，使方块被破坏且**无任何掉落**。

#### **逻辑 2: 燧石给树木去皮 (`UseBlockCallback`)**
*   **监听目标：** 所有 `#minecraft:logs` 标签下的方块（不包括去皮变种）。
*   **流程：**
    1.  玩家右键点击原木方块。
    2.  检查玩家主手物品是否为 `Items.FLINT`。
    3.  如果是：
        *   将目标方块替换为其对应的“去皮”变种（例如 `OAK_LOG` -> `STRIPPED_OAK_LOG`）。
        *   触发一次物品耐久消耗（即使最大耐久为0，调用 `damage` 方法也会使其损坏消失）。
        *   播放木头被剥离的音效 (`SoundEvents.ITEM_AXE_STRIP`)。
        *   返回 `ActionResult.SUCCESS` 以取消后续交互。

#### **逻辑 3: 矿石挖掘后果 (`BlockBreakCallback`)**
*   **监听目标：** 所有 `#minecraft:ores` 标签下的方块。
*   **流程：**
    1.  检查玩家使用的物品是否具有 `silktouch` 附魔。
    2.  **如果有精准采集：** 取消事件，**不执行任何额外逻辑**，让原版机制生效（100%掉落方块本身）。
    3.  **如果没有精准采集：**
        *   取消原版掉落。
        *   生成一个随机数 `R` (0-1)。
        *   **如果 `R < 0.3`：** 在方块位置将矿石方块替换为对应的“基岩”方块（如 `STONE`， `DEEPSLATE`， `NETHERRACK`）。
        *   **如果 `0.3 <= R < 0.8`：** 调用原版该矿石的默认战利品表，给予玩家正常掉落物（如粗铁）。
        *   **如果 `R >= 0.8`：** 方块被破坏，**无任何掉落物**。
        *   **（优化）** 此逻辑同样应通过**重写矿石战利品表**来实现，战利品表可以包含“设置方块”、“物品掉落”、“空”等不同结果池，并按权重随机选择。

---

### **三、 合成与配方系统 (数据生成)**

#### **Datagen 任务 1: 合成配方 (Recipes)**
*   **工作台：** 创建一个 **`shapeless`** 配方，将原版工作台配方替换为：`[“stripped_oak_log”， “leather”， “stick”， “iron_ingot”]`。输出：`crafting_table`。
*   **熔炉：** 创建一个 **`shaped`** 配方，替换原版熔炉配方。
    ```json
    图案： [
      “CCC”，
      “C C”，
      “BIB”
    ]
    键： C -> “cobblestone”， I -> “iron_ingot”， B -> “brick”
    输出： “furnace”
    ```
*   **木质/石质工具：** 为每一个原版木质和石质工具配方创建**新的合成配方**。
    *   **模式：** 在原版配方JSON的基础上，在 `pattern` 中增加一行或一列，在 `key` 中增加 `“S”: { “tag”: “minecraft:slime_balls_or_string” }`（这是一个**自定义的合成标签**，见下文）。
    *   **目的：** 使合成时必须额外提供一个粘液球 **或** 一根线。

#### **Datagen 任务 2: 熔炉/烟熏炉等配方 (Furnace Recipes)**
*   **烧制失败：** 为 `#minecraft:stone_crafting_materials`（或自定义的 `yourmod:smeltable_stones` 标签）中的所有物品创建“烧制”配方。
    *   **输入：** 对应石头物品。
    *   **输出：** **`minecraft:air`**。
    *   **经验：** `0`。
    *   **`condition`:** 添加一个自定义的 `RecipeCondition`，使其有 **80%** 的概率在加载时被跳过（即配方无效）。或者，更简单的方法是在 `BlockBreakCallback` 中监听熔炉输出事件，但这不够数据驱动。**推荐使用条件配方**。
*   **禁用平滑石头烧制：** **不生成**任何从石头到平滑石头的原版烧制配方。确保你的数据包优先级高于原版，从而覆盖它。

#### **Datagen 任务 3: 切石机配方 (Stonecutter Recipes) & 重命名**
*   **重命名：** 在 `assets/minecraft/lang/zh_cn.json` 中，添加键值对 `“block.minecraft.stonecutter”: “切削机”`。
*   **新增配方：** 为每一组石头（如 `stone` -> `smooth_stone`， `granite` -> `smooth_granite`）创建切石机配方。

#### **Datagen 任务 4: 合成标签 (Recipe Tags)**
*   创建一个自定义的合成标签 `c:slime_balls_or_string`（`c` 是Convention命名空间），将 `minecraft:slime_ball` 和 `minecraft:string` 物品加入此标签。在工具合成配方的 `key` 中引用此标签。

#### **Datagen 任务 5: 战利品表 (Loot Tables)**
*   **原木战利品表：** 重写所有原木方块的战利品表。
    *   **条件：** `match_tool`，检查工具是否具有 `silktouch` 附魔。如果是，则掉落自身。
    *   **条件：** `match_tool`，检查工具是否适用于 `#minecraft:mineable/axe`。如果是，则进入一个**随机池**：
        *   条目1 (权重30): 掉落自身。
        *   条目2 (权重40): 掉落 `stick`，数量 `1-4`。
        *   条目3 (权重10): 掉落对应树苗。
        *   条目4 (权重20): 无掉落 (`empty`)。
    *   **默认情况（工具无效）：** 无掉落 (`empty`)。
*   **矿石战利品表：** 重写所有矿石方块的战利品表（实现逻辑3中描述的概率行为）。

---

### **四、 总结与文件结构**

您的模组项目文件结构应大致如下：

```
src/main/java/com/example/hardcoretree/
├── mixin/
│   ├── PlayerMixin.java        # 徒手伤害
│   ├── MiningSpeedMixin.java   # 全局挖掘减速
│   └── FlintItemMixin.java     # 燧石属性
├── event/
│   ├── BlockBreakHandler.java  # 处理原木/矿石挖掘（调用战利品表）
│   └── BlockInteractionHandler.java # 处理燧石去皮
├── data/
│   └── DataGenerators.java     # 集中注册所有数据生成器
└── datagen/
    ├── ModRecipesProvider.java
    ├── ModLootTableProvider.java
    ├── ModItemTagsProvider.java
    └── ... (其他Providers)

src/main/resources/
├── fabric.mod.json
├── yourmod.mixins.json
└── assets/minecraft/lang/zh_cn.json # 切石机重命名
```

**下一步行动建议：**
1.  使用 `fabric-example-mod` 模板创建一个新的Fabric 1.21项目。
2.  优先实现 **Mixin** 部分，测试全局减速、徒手伤害和燧石属性。
3.  实现 **`BlockBreakCallback`** 和 **`UseBlockCallback`** 事件监听，测试原木无掉落、燧石去皮功能。
4.  搭建 **`Datagen`** 框架，从修改合成配方和重命名开始，逐步实现复杂的战利品表和条件配方。