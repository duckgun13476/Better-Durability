# BetterDurabilityCommunity

受保护的工具和装备耗尽耐久时不会消失，而是在最后一点耐久进入「已损坏」状态。物品名称会带上红色后缀；修复物品即可恢复正常，无需重新附魔。

损坏的手持工具仍可应急：直接近战伤害和挖掘速度降至未附魔时的四分之一，挖掘速度最高不超过石镐挖同一方块的速度。附魔仍保存在物品上，但损坏工具不再获得附魔效果。损坏盔甲不提供护甲和韧性，损坏的冰霜行者靴子不会让水面结冰。

## 版本与安装

Forge 本地构建覆盖 1.14.4、1.15.2、1.16.5、1.17.1、1.18.2、1.19.2、1.20.1；NeoForge 支持 1.21.1；Fabric 支持 1.18.2、1.19.2、1.20.1、1.21.1 和 26.1.2、26.2、26.3。客户端和服务端都应安装与加载器和游戏版本相符的 jar。Fabric 版需要 Fabric API，不要求安装机械动力或连锁采矿模组。

Fabric 1.20.1 的配置位于服务器游戏目录下的 `config/betterdurability-gameplay.json`。保存后会自动重载，也可由管理员执行 `/betterdurability reload`；已连接的玩家无需重进服务器。

## Fabric 本地构建与回归

从仓库根目录执行：

```bat
gradlew.bat -p project/fabric/1.20.1 build
gradlew.bat -p project/fabric/1.20.1/regression runGameTestServer
gradlew.bat -p project/fabric/1.20.1/regression runClient
```

第一条命令将可安装的 jar 写入 `output/<模组版本>/`。后两条分别用该 jar 检查服务端玩法和客户端提示；测试模组不会进入发布包。以上命令均不会上传发布。
