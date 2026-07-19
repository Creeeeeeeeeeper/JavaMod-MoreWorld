# MoreWorld

Minecraft Fabric 1.26.2 多世界管理模组。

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
- **种子**: 长整数，默认为当前时间戳
- **生成器**: `normal`（默认）、`flat`、`nether`、`end`

示例：
```
/moreworld create mining 12345 normal
/moreworld create flatworld 0 flat
```

### /moreworld tp

传送到指定维度出生点。支持传送回原版维度。

```
/moreworld tp <名称>
```

可传送的目标：
- `overworld` — 主世界
- `the_nether` — 地狱
- `the_end` — 末地
- 自定义维度名称（创建过的）

示例：
```
/moreworld tp overworld
/moreworld tp hello
```

### /moreworld list

列出所有自世界。

显示每个世界的名称、生成器类型、种子和当前在线人数。

### /moreworld info

查看指定世界的详细信息。

```
/moreworld info <名称>
```

### /moreworld delete

删除指定世界，需要二次确认。

```
/moreworld delete <名称>
/moreworld delete <名称> confirm
```

不带 `confirm` 时仅提示确认，加上 `confirm` 执行删除。

### /moreworld reload

从存储文件重新加载并重建所有自定义世界。

服务器重启后会自动执行此操作，一般不需要手动使用。

## 注意事项

- 删除世界只从内存和配置中移除，不会删除存档文件夹
- 世界名称全局唯一，创建时不能与已有世界重名
- 传送目标必须是已存在的世界
- 每个新世界的出生点默认为 (0, 64, 0)
- 自定义维度存储在当前存档的 `dimensions/minecraft/` 目录下，确保你在正确的存档中执行命令
