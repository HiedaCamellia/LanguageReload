# LanguageReloadUnofficial 2.0.1 verification

The four independent worktrees are siblings of this checkout. Use the existing Gradle wrappers. Set JAVA_HOME for the current PowerShell process to JDK 17 for Forge 1.20.1, JDK 21 for NeoForge 1.21.1 or JDK 25 for 26.x.

| Worktree suffix | Minecraft | javafml | Dependency | Other loader probe |
| --- | --- | --- | --- | --- |
| 1201 | [1.20.1] | [47,) | forge [47.3.0,) | 47.4.32 |
| 1211 | [1.21.1] | [4,) | neoforge [21.1.69,) | 21.1.238 |
| 2612 | [26.1.2] | [11,) | neoforge [26.1.2.130,) | 26.1.2.131 range check only |
| 263 | [26.3] | [12,) | neoforge [26.3.0.119,) | 26.3.0.120 range check only |

The floors are the verified project baselines. They do not establish that every older build is broken or that every later build works. The last two rows use synthetic upper probes because the NeoForge Maven listing had no newer stable build in either line at the time of verification. No upper bound applies to the mod loader. The Minecraft dependency remains exact.

## From each worktree

Run the client commands separately. The search documents in each worktree list the additional viewer flags and test limitations.

```powershell
# 1201
.\gradlew.bat -PheadlessSmoke runClient -x downloadAssets
.\gradlew.bat "-Pforge_version=47.4.32" -PheadlessSmoke runClient -x downloadAssets
# 1211
.\gradlew.bat -PheadlessSmoke runClient
.\gradlew.bat "-Pneo_version=21.1.238" -PheadlessSmoke "-PjeiVersion=19.69.0.457" runClient
# 2612 and 263
.\gradlew.bat -PheadlessSmoke runClient
.\gradlew.bat -PheadlessSmoke -PjeiSmoke runClient
.\gradlew.bat -PheadlessSmoke -PreiSmoke runClient
# 263 graphical client
.\gradlew.bat -PsearchSmoke runClient
# Finish in each worktree without test properties
.\gradlew.bat build
```

Check the JUnit XML under build/test-results/test and the smoke markers in the run output. The client checks use development runs. A separate metadata check below reads the actual distribution archives. Use the Forge -all.jar for installation. It contains MixinExtras. Avoid installing the thin jar alongside it.

## Archive validation

From LanguageReload-263, run the following with JDK 25 after all four builds. The source launcher uses NightConfig and Maven Artifact from the local Gradle cache. It parses every TOML, checks the mod id, 2.0.1, Kaguya154, exact game ranges, lower and higher version comparisons, and looks for test or viewer classes in the packaged mods. The source and third-party license files remain under their original copyright holders.

```powershell
$m="$HOME/.gradle/caches/modules-2/files-2.1"
$cp=('com.electronwill.night-config/core/3.9.0','com.electronwill.night-config/toml/3.9.0','org.apache.maven/maven-artifact/3.10.0','org.apache.commons/commons-lang3/3.19.0'|ForEach-Object {(Get-ChildItem "$m/$_/*/*.jar"|Select-Object -First 1).FullName}) -join ';'
java -cp $cp docs/VerifyRelease.java
```

## Language order regression

The 2.0.1 builds include the language order fix tested in the final 2.0.0 development clients. The config validator accepts lists of strings regardless of their concrete list implementation. The headless test checks both current and previous fallback lists before and after a TOML round trip. Look for LANGUAGE_CONFIG_ROUNDTRIP_PASS and HEADLESS_SEARCH_PASS.

For a manual check, select Simplified Chinese, add English and Traditional Chinese, reorder the list and save. Wait for the file watcher, reopen the screen and compare the order. Repeat without English and with an empty fallback list. Restart the game and check the last saved order again.

The version bump does not change runtime code. The development client checks preceded the bump. Use SHA256-2.0.1.txt to identify the local builds described here.
