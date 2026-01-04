# 崩溃问题修复记录

本文档记录了开发过程中遇到的所有导致程序崩溃的问题，以及相应的解决方案。在后续开发新功能或修复bug时，请参考本文档以避免同样的问题。

---

## 问题分类

### 1. Mixin 注入目标方法不存在

#### 问题 1.1: ItemRendererMixin - getModel 方法不存在

**错误信息：**
```
InvalidInjectionException: @Inject annotation on onGetModel could not find any targets matching 'getModel' in net/minecraft/class_918
```

**问题描述：**
- Mixin 尝试注入 `ItemRenderer.getModel` 方法
- 该方法在 Minecraft 1.21 中已被移除或改名

**解决方案：**
- 删除 `ItemRendererMixin.java`
- 从 `axe.mixins.json` 中移除相关引用

**预防措施：**
- 在创建 Mixin 前，先确认目标方法在当前 Minecraft 版本中存在
- 使用 Yarn mappings 或 IDE 的代码补全功能验证方法签名
- 如果方法不存在，考虑使用替代方案或移除该功能

---

#### 问题 1.2: HeldItemRendererMixin - renderItem 方法不存在

**错误信息：**
```
InvalidInjectionException: @Inject annotation on onRenderItem could not find any targets matching 'renderItem' in net/minecraft/class_759
```

**问题描述：**
- Mixin 尝试注入 `HeldItemRenderer.renderItem` 方法
- 该方法在 Minecraft 1.21 中已被移除或改名

**解决方案：**
- 删除 `HeldItemRendererMixin.java`
- 从 `axe.mixins.json` 中移除相关引用

**预防措施：**
- 同问题 1.1

---

#### 问题 1.3: FirstPersonRendererMixin - renderItem 方法不存在

**错误信息：**
```
InvalidInjectionException: @Inject annotation on onRenderItem could not find any targets matching 'renderItem' in net/minecraft/class_759
```

**问题描述：**
- Mixin 尝试注入 `HeldItemRenderer.renderItem` 方法（用于格挡时贴图旋转）
- 该方法在 Minecraft 1.21 中不存在

**解决方案：**
- 删除 `FirstPersonRendererMixin.java`
- 从 `axe.mixins.json` 中移除相关引用
- 功能影响：格挡时贴图旋转135度功能暂时无法实现

**预防措施：**
- 同问题 1.1
- 对于非核心功能，如果 API 不支持，可以考虑暂时移除

---

#### 问题 1.4: PlayerEntityClientMixin - attack 方法不存在

**错误信息：**
```
InvalidInjectionException: @Inject annotation on onAttack could not find any targets matching 'attack' in net/minecraft/class_746
```

**问题描述：**
- Mixin 尝试注入 `ClientPlayerEntity.attack` 方法
- 该方法在 Minecraft 1.21 中不存在或已改名

**解决方案：**
- 删除 `PlayerEntityClientMixin.java`
- 从 `axe.mixins.json` 中移除相关引用
- 功能影响：客户端攻击监听功能移除，但攻击状态仍可通过服务器数据包同步

**预防措施：**
- 同问题 1.1
- 客户端功能可以通过服务器数据包同步实现，不一定需要客户端 Mixin

---

### 2. Mixin @Shadow 字段不存在

#### 问题 2.1: PlayerEntityAttackMixin - lastAttackedTicks 字段不存在

**错误信息：**
```
InvalidMixinException: @Shadow field field_6273 was not located in the target class net.minecraft.class_1657
```

**问题描述：**
- Mixin 尝试使用 `@Shadow` 访问 `PlayerEntity.lastAttackedTicks` 字段
- 该字段在 Minecraft 1.21 中不存在或已改名（可能是 protected 访问限制）

**解决方案：**
- 删除 `PlayerEntityAttackMixin.java`
- 创建新的 `PlayerEntityAttackCooldownMixin.java`，使用 `@Inject` 注入 `getAttackCooldownProgress` 方法
- 通过修改返回值来实现无攻击间隔（返回 1.0f 表示冷却完成）

**代码示例：**
```java
@Mixin(PlayerEntity.class)
public class PlayerEntityAttackCooldownMixin {
    @Inject(method = "getAttackCooldownProgress", at = @At("RETURN"), cancellable = true)
    private void modifyAttackCooldownProgress(float baseTime, CallbackInfoReturnable<Float> cir) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        ItemStack mainHand = player.getMainHandStack();
        
        if (mainHand.isOf(AxeMod.WHIRLWIND_DAGGER)) {
            cir.setReturnValue(1.0f); // 总是返回1.0，表示攻击冷却完成
        }
    }
}
```

**预防措施：**
- 避免使用 `@Shadow` 访问可能不存在的字段
- 优先使用 `@Inject` 注入方法，通过修改参数或返回值来实现功能
- 如果必须访问字段，考虑使用反射（但要注意性能和安全）

---

### 3. 数据包重复注册

#### 问题 3.1: SuperAxeAttackPacketClient - 数据包类型重复注册

**错误信息：**
```
IllegalArgumentException: Packet type class_9154[id=axe:super_axe_attack] is already registered!
```

**问题描述：**
- 数据包类型在 `SuperAxeAttackPacket.register()` 中注册了一次
- 在 `SuperAxeAttackPacketClient.register()` 中又注册了一次
- Fabric API 不允许重复注册同一个数据包类型

**解决方案：**
- 修改 `SuperAxeAttackPacketClient.register()`，移除数据包类型注册
- 只保留客户端接收器注册（`ClientPlayNetworking.registerGlobalReceiver`）
- 数据包类型只在服务器端注册一次

**代码示例：**
```java
// 服务器端：SuperAxeAttackPacket.java
public static void register() {
    PayloadTypeRegistry.playS2C().register(PACKET_ID, CODEC);
}

// 客户端：SuperAxeAttackPacketClient.java
public static void register() {
    // 不要重复注册数据包类型！
    // 只注册接收器
    ClientPlayNetworking.registerGlobalReceiver(
        SuperAxeAttackPacket.PACKET_ID,
        (payload, context) -> {
            // 处理数据包
        }
    );
}
```

**预防措施：**
- 数据包类型注册应该在服务器端（`ModInitializer`）进行
- 客户端只注册接收器，不注册数据包类型
- 在代码中添加注释说明注册位置

---

## 通用预防措施

### 1. 检查 Minecraft 版本兼容性

在创建 Mixin 或使用 API 前：
- 确认目标 Minecraft 版本
- 检查 Fabric API 版本兼容性
- 查看 Yarn mappings 或 Mojang mappings 确认方法/字段是否存在

### 2. 使用正确的 Mixin 注入方式

**优先顺序：**
1. `@Inject` - 注入方法（最安全）
2. `@ModifyVariable` - 修改变量（需要 MixinExtras）
3. `@ModifyReturnValue` - 修改返回值（需要 MixinExtras）
4. `@Shadow` - 访问字段（最危险，容易出错）

### 3. 测试 Mixin 的正确性

- 在开发环境中先测试 Mixin 是否能正确注入
- 查看 Mixin 日志确认是否有警告
- 如果 Mixin 失败，立即移除或修复，不要继续开发

### 4. 数据包注册规范

- **服务器端（ModInitializer）**：注册数据包类型
- **客户端（ClientModInitializer）**：只注册接收器
- 使用清晰的命名和注释说明注册位置

### 5. 功能降级策略

如果某个功能由于 API 限制无法实现：
- 评估功能的重要性（核心功能 vs 辅助功能）
- 对于非核心功能，可以考虑暂时移除
- 在文档中记录功能限制和原因
- 未来 Minecraft 版本更新时再尝试实现

---

## 已移除的功能

由于 Minecraft 1.21 API 变化，以下功能暂时无法实现：

1. **格挡时贴图旋转135度**
   - 原因：`HeldItemRenderer.renderItem` 方法不存在
   - 影响：视觉效果缺失，但格挡功能本身正常

2. **客户端攻击监听**
   - 原因：`ClientPlayerEntity.attack` 方法不存在
   - 影响：攻击状态通过服务器数据包同步，功能正常

---

## 参考资源

- [Fabric Wiki - Mixin](https://fabricmc.net/wiki/tutorial:mixin)
- [Mixin Documentation](https://github.com/SpongePowered/Mixin/wiki)
- [Fabric API Documentation](https://github.com/FabricMC/fabric)
- [Yarn Mappings](https://github.com/FabricMC/yarn)

---

## 更新记录

- **2025-12-22**: 初始版本，记录所有崩溃问题及解决方案
- **2025-12-22**: 添加 HeldItemRendererMixin 崩溃问题（renderFirstPersonItem 方法不存在），改用 ItemPropertyFunction 实现格挡旋转

