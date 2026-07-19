# MoreWorld

Minecraft Fabric 26.2 多世界管理模组。

在游戏内创建、删除、传送、查看自定义维度，世界配置持久化存储，服务器重启后自动重建。

## 命令

### 权限说明

| 命令 | 需要OP |
|------|--------|
| `tp`、`list`、`info` | 不需要，所有玩家可用 |
| `create`、`delete`、`setspawn`、`rmspawn`、`grant`、`depriv`、`reload` | 需要OP（权限等级2） |

### /moreworld create

创建新世界。支持命名空间，不写命名空间默认 `minecraft:`。

```
/moreworld create <名称>
/moreworld create <名称> <种子>
/moreworld create <名称> generator <生成器>
/moreworld create <名称> <种子> <生成器>
```

- **名称**: 支持 `namespace:path` 格式，例如 `mining`、`foo:bar`
- **种子**: 长整数，默认为随机数
- **生成器**: `normal`（默认）、`flat`、`nether`、`end`

示例：
```
/moreworld create mining 12345 normal
/moreworld create flatworld 0 flat
/moreworld create foo:bar
/moreworld create mymod:arena flat
/moreworld create demo generator flat
```

### /moreworld tp

传送玩家到指定维度。支持传送多个玩家。

```
/moreworld tp <玩家> <世界>
/moreworld tp <玩家> <世界> <x> <y> <z>
/moreworld tp <玩家> <世界> withspawn
```

- **玩家**: 玩家名或目标选择器（如 `@p`、`@a`），支持传送多个玩家
- **世界**: 完整名称如 `minecraft:overworld`、`foo:bar`，tab补全会显示完整名称
- **坐标**: 可选，指定具体传送位置
- **withspawn**: 忽略之前保存的位置，强制传送到 setspawn 设置的位置

传送优先级（不带坐标时）：
1. 之前在该世界保存过位置 → 传送到保存的位置
2. 没保存过 → 有 setspawn → 传送到 setspawn 位置（含朝向）
3. 都没有 → 传送到世界默认出生点 (0, 64, 0)

权限规则：
- OP 可以传送任何人，免费
- 非OP只能传送自己（`@s`），且需要消耗传送次数，传送次数由OP使用grant命令授予
- 非OP传送他人会被拒绝

示例：
```
/moreworld tp @p minecraft:overworld
/moreworld tp @a minecraft:hello withspawn
/moreworld tp Steve foo:bar 100 64 200
```

### /moreworld setspawn

设置世界的自定义出生点（保存位置和朝向），需要OP。

```
/moreworld setspawn <世界> <坐标>
```

- 设置时会保存你当前的朝向
- 重复设置会覆盖旧值，不需要先 `rmspawn`

### /moreworld rmspawn

移除世界的自定义出生点，恢复使用世界默认出生点，需要OP。

```
/moreworld rmspawn <世界>
```

### /moreworld grant

授予玩家传送次数，需要OP。

```
/moreworld grant <玩家> <次数>
```

### /moreworld depriv

剥夺玩家传送次数，需要OP。

```
/moreworld depriv <玩家>           # 剥夺所有次数
/moreworld depriv <玩家> <次数>    # 剥夺指定次数
```

### /moreworld list

列出所有自定义世界。显示名称、生成器类型、种子和当前在线人数。

### /moreworld info

查看指定世界的详细信息。

```
/moreworld info <名称>
```

### /moreworld delete

删除指定世界（同时清除磁盘文件），需要OP。

```
/moreworld delete <名称>
```

- 如果世界内还有玩家，禁止删除
- 无法删除主世界、地狱、末地
- 如果该命名空间下没有其他世界，自动删除命名空间文件夹

### /moreworld reload

从存储文件重新加载并重建所有自定义世界，需要OP。

服务器重启后会自动执行此操作，一般不需要手动使用。

## 命名空间

世界名称支持 `namespace:path` 格式：
- 不写命名空间默认 `minecraft:`，例如 `hello` → `minecraft:hello`
- 自定义命名空间如 `foo:bar`，维度文件夹在 `dimensions/foo/bar/`
- 删除世界时，如果该命名空间下没有其他世界，自动清理命名空间文件夹
- Tab补全会显示完整的 `namespace:path` 格式

## 数据存储

| 文件 | 说明 |
|------|------|
| `data/moreworld/worlds.dat` | 世界配置（名称、种子、生成器） |
| `data/moreworld/player_positions.dat` | 玩家跨维度位置记录 |
| `data/moreworld/tp_counts.dat` | 玩家传送次数 |
| `data/moreworld/world_spawns.dat` | 世界自定义出生点 |
| `dimensions/<namespace>/<name>/` | 维度存档数据 |
