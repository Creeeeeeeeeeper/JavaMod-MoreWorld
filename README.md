# MoreWorld

Minecraft Fabric 26.2 多世界管理模组。

在游戏内创建、删除、传送、查看自定义维度，世界配置持久化存储，服务器重启后自动重建。

## 命令

所有命令需要权限等级 2（OP 等级 2 或更高）。

### /moreworld create

创建新世界。

```
/moreworld create <名称>
/moreworld create <名称> <种子>
/moreworld create <名称> <种子> <生成器>
```

- **名称**: 仅支持小写字母和数字，例如 `mining`、`parkour`
- **种子**: 长整数，默认为随机数
- **生成器**: `normal`（默认）、`flat`、`nether`、`end`

示例：
```
/moreworld create mining 12345 normal
/moreworld create flatworld 0 flat
```

### /moreworld tp

传送玩家到指定维度。支持保存和恢复位置。

```
/moreworld tp <玩家> <世界>
/moreworld tp <玩家> <世界> <x> <y> <z>
```

- **世界**: `overworld`、`the_nether`、`the_end` 或自定义维度名称
- **玩家**: 玩家名或目标选择器（如 `@p`、`@a`）
- **坐标**: 可选，不提供则恢复之前保存的位置或使用世界出生点

行为：
1. 传送前自动保存玩家在当前维度的位置
2. 如果指定了坐标，传送到该坐标
3. 如果未指定坐标，尝试恢复之前保存的位置
4. 如果没有保存过的位置，传送到世界出生点 (0, 64, 0)

示例：
```
/moreworld tp @p overworld
/moreworld tp Steve hello 100 64 200
/moreworld tp @a the_nether
```

### /moreworld list

列出所有自定义世界。

显示每个世界的名称、生成器类型、种子和当前在线人数。

### /moreworld info

查看指定世界的详细信息。

```
/moreworld info <名称>
```

### /moreworld delete

删除指定世界（同时清除磁盘文件），需要二次确认。

```
/moreworld delete <名称>
/moreworld delete <名称> confirm
```

- 不带 `confirm` 时仅提示确认
- 如果世界内还有玩家，禁止删除
- 无法删除主世界、地狱、末地

### /moreworld reload

从存储文件重新加载并重建所有自定义世界。

服务器重启后会自动执行此操作，一般不需要手动使用。

## 注意事项

- 删除世界会同时清除磁盘上的维度文件夹
- 世界名称全局唯一，创建时不能与已有世界重名
- 传送目标必须是已存在的世界
- 每个新世界的出生点默认为 (0, 64, 0)
- 自定义维度存储在当前存档的 `dimensions/minecraft/` 目录下
- 玩家位置会自动保存，跨维度传送后可恢复
