# Fabric 26 regression fixture

This standalone Loom project consumes the actual release JAR from `output/<release-version>` and keeps all test code, reports, run directories, and auxiliary client mods outside the product source set. Its fixture JAR is only for local regression use.

The same source can target 26.1.2, 26.2, or 26.3 with `-PbdcMcVersion=<version>`. Each target has a separate Gradle build directory and game directory. The default client endpoint is the matching local fixture port; override it with `-PbdcClientServerAddress=127.0.0.1:<port>` when joining a separately prepared isolated server. Set `-PbdcClientUsername=<name>` to reuse an offline test identity across isolated targets. Optional client-only compatibility jars can be passed as semicolon-separated absolute paths with `-PbdcClientModJars=<path1>;<path2>`; they are runtime dependencies and never enter the product artifact. The server config sets `op-permission-level=2` for the authorized `/betterdurability reload` regression.

Use the BDC 9.7.0 wrapper and the shared Gradle cache/JDK 25:

```powershell
$root = 'C:\F\MC_Project_Combined\BetterDurabilityCommunity-fabric26'
& "$root\project\fabric\26-common\gradlew.bat" -p "$root\project\fabric\26-regression" '-PbdcMcVersion=26.1.2' --gradle-user-home 'C:\Users\19072\.gradle' '-Dorg.gradle.java.home=C:\Users\19072\.jdks\jdk-25.0.4+7' --no-daemon --max-workers=2 --console=plain runGameTestServer
```

The focused GameTest report is written under `run/26.1.2-gametest-report.xml`. To start the native client at the menu without connecting to a server, pass `-PbdcClientMenuOnly=true`. To enable the separately installed MCP client bridge for `runClient`, pass `-PmcpJar=<absolute path to the matching Fabric MCP JAR>`; this remains a fixture runtime dependency and is never packaged into BetterDurabilityCommunity.
