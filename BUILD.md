# Build (Fabric, Minecraft 26.1.2)
Needs **JDK 25**, Gradle 9.3+ wrapper, internet for Loom/Minecraft.
    gradle wrapper --gradle-version 9.4.0     # once, creates ./gradlew
    JAVA_HOME=<jdk25> ./gradlew :platform:fabric:build
Jar: platform/fabric/build/libs/. Drop it plus Fabric API 0.145.4+26.1.2 into a Fabric 0.19.1 server's `mods/`.
Players join with a normal unmodded client (server-side mod).

## Lines most likely to need fixes (not compiled by me; unverified against 26.1 APIs)
- `MenuGui`: ChestMenu constructor, `clicked(...)` signature
- `FabricPlatform.item()`: registry `getValue` / `Identifier.withDefaultNamespace`
- `FabricPlatform.spawnNpc()`: `EntityType.create(level, EntitySpawnReason)`
- permission checks (`src.hasPermission(2)`, `isOp(nameAndId())`)
- `UseEntityCallback` / `UseItemCallback` return type (`InteractionResult`)
Send me the compiler errors and I will fix them.
