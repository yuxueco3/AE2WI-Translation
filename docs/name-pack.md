# 名称包格式 1

单个 UTF-8 JSON，最多 128 MiB。文件缺字段、错误格式或空值会拒绝；写入使用同目录临时文件，重新读取验证后原子替换。

```json
{
  "format": 1,
  "minecraft": "1.7.10",
  "language": "zh_CN",
  "mods": {"appliedenergistics2": "rv3-beta-1095-GTNH"},
  "translations": {"tile.stone.name": "石头"},
  "names": {"item|minecraft:stone|0|none": "石头"},
  "report": {"successfulNames": "1", "failedEntries": "0"}
}
```

这是格式示例，实际包由客户端生成。所有 map 的值必须是字符串；`mods`、`translations`、`names`、`report` 必须存在。`report` 包含采集目录、词典分类说明、计数及 `failure.N`，不表示整包翻译覆盖率。

物品键：`item|注册名|元数据|NBT摘要`。流体键：`fluid|已注册流体名|NBT摘要`。数量和本地数字注册 ID 不参与键。AE2FC 液滴按已核对的 `Fluid`、`FluidTag` 还原流体；玩家改名先于映射处理。

无标签用 `none`；存在标签时，按标准 NBT 二进制读取类型，compound 键排序，保留列表顺序、数值类型及所有字段，再对确定性表示取 SHA-256。空 compound 与无标签不同，不删除未经证明与名称无关的字段。因此同一物品附加新的 NBT 后可能无法命中精确名称，会继续走局部词典。

不应手工根据英文名称反推或编辑身份。两端共有模组版本不符时拒绝精确名称；服务端关键模组缺少对应导出版本时也拒绝。精确映射拒绝不影响明确中文词典，但日志会要求重新导出。
