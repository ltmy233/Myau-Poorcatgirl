buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("com.google.code.gson:gson:2.10.1")
    }
}
import org.apache.commons.lang3.SystemUtils
plugins {
    idea
    java
    id("gg.essential.loom") version "1.2.8"
    id("dev.architectury.architectury-pack200") version "0.1.3"
    id("com.github.johnrengelman.shadow") version "8.1.1"
}
// 常量
val baseGroup: String by project
val mcVersion: String by project
val version: String by project
val mixinGroup = "$baseGroup.mixin"
val modid: String by project
val jarName: String by project
val transformerFile = file("src/main/resources/accesstransformer.cfg")
// JDK 版本
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(8))
}
// MC 相关配置
loom {
    log4jConfigs.from(file("log4j2.xml"))
    runConfigs {
        "client" {
            if (SystemUtils.IS_OS_MAC_OSX) {
                // macOS 上这个参数会崩，得去掉
                vmArgs.remove("-XstartOnFirstThread")
            }
            // Loom 1.x 不再提供 launchConfigs，Mixin 在开发环境不会被自动启用。
            // 必须手动注入 MixinTweaker，否则 MixinMinecraft 不会执行 new Poorcatgirl()，
            // 客户端就只是一个纯 Forge，没有任何模组功能。
            property("mixin.debug", "true")
            programArgs("--tweakClass", "org.spongepowered.asm.launch.MixinTweaker")
        }
        remove(getByName("server"))
    }
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
        // 不用 mixin 的话把这行删了
        mixinConfig("mixins.$modid.json")
	    if (transformerFile.exists()) {
			println("Installing access transformer")
		    accessTransformer(transformerFile)
	    }
    }
    // 不用 mixin 的话把这几行删了
    mixin {
        defaultRefmapName.set("mixins.$modid.refmap.json")
    }
}
sourceSets.main {
    output.setResourcesDir(sourceSets.main.flatMap { it.java.classesDirectory })
}
// 依赖
repositories {
    maven("https://maven.aliyun.com/repository/central")
    maven("https://maven.aliyun.com/repository/public")
    mavenCentral()
    maven("https://repo.spongepowered.org/maven/")
    // 不想用正版账号登录测试的话，把这行删了
    maven("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1")
}
val shadowImpl: Configuration by configurations.creating {
    configurations.implementation.get().extendsFrom(this)
}
dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    forge("net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")
    // 不用 mixin 的话把这几行删了
    shadowImpl("org.spongepowered:mixin:0.7.11-SNAPSHOT") {
        isTransitive = false
    }
    annotationProcessor("org.spongepowered:mixin:0.8.5-SNAPSHOT")
    annotationProcessor("com.google.code.gson:gson:2.10.1")
    annotationProcessor("com.google.guava:guava:32.1.2-jre")
    // 不想用正版账号登录测试的话，把这行删了
    runtimeOnly("me.djtheredstoner:DevAuth-forge-legacy:1.2.1")
    // 网易云播放器：MP3 解码 + 登录二维码生成
    shadowImpl("javazoom:jlayer:1.0.1") {
        isTransitive = false
    }
    shadowImpl("io.nayuki:qrcodegen:1.8.0") {
        isTransitive = false
    }
    // RC-Client 的原始鼠标：直接读 Win32 Raw Input
    shadowImpl("net.java.dev.jna:jna:3.4.0") {
        isTransitive = false
    }
}
// Essential 只在编译时用到，给 MixinGameProfileManager 那个兼容混入用
// 想编译这个兼容混入，把 Essential (forge_1.8.9).jar 放到 libs/essential-compile.jar
val essentialJar: File = file("libs/essential-compile.jar")
if (essentialJar.isFile) {
    dependencies { compileOnly(files(essentialJar)) }
} else {
    println("WARNING: libs/essential-compile.jar not found, Essential compat mixin is excluded from the build")
    sourceSets.main {
        java.exclude("poorcatgirl/mixin/MixinGameProfileManager.java")
    }
}
// Sidebar Revamp 只在编译时用到，给 MixinGuiSidebar 的记分板圆角用
if (file("libs/sidebar-revamp.jar").isFile) {
    dependencies { compileOnly(files("libs/sidebar-revamp.jar")) }
} else {
    println("WARNING: sidebar-revamp.jar not found, MixinGuiSidebar will not compile")
}
// 任务
tasks.withType(JavaCompile::class) {
    options.encoding = "UTF-8"
}
tasks.withType(org.gradle.jvm.tasks.Jar::class) {
    archiveBaseName.set(jarName)
    manifest.attributes.run {
        this["FMLCorePluginContainsFMLMod"] = "true"
        this["ForceLoadAsMod"] = "true"
        // 不用 mixin 的话把这几行删了
        this["TweakClass"] = "org.spongepowered.asm.launch.MixinTweaker"
        this["MixinConfigs"] = "mixins.$modid.json"
	    if (transformerFile.exists())
			this["FMLAT"] = "${modid}_at.cfg"
    }
}
tasks.processResources {
    inputs.property("version", project.version)
    inputs.property("mcversion", mcVersion)
    inputs.property("modid", modid)
    inputs.property("basePackage", baseGroup)
    filesMatching(listOf("mcmod.info", "mixins.$modid.json","version.json")) {
        expand(inputs.properties)
    }
    rename("accesstransformer.cfg", "META-INF/${modid}_at.cfg")
}
val remapJar by tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar") {
    archiveClassifier.set("")
    archiveVersion.set("")
    from(tasks.shadowJar)
    input.set(tasks.shadowJar.get().archiveFile)
}
tasks.jar {
    archiveClassifier.set("without-deps")
    destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
}
tasks.shadowJar {
    destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
    archiveClassifier.set("non-obfuscated-with-deps")
    configurations = listOf(shadowImpl)
    doLast {
        configurations.forEach {
            println("Copying dependencies into mod: ${it.files}")
        }
    }
    // 以后要打包别的依赖进来，relocate 写这儿
    fun relocate(name: String) = relocate(name, "$baseGroup.deps.$name")
}
tasks.assemble.get().dependsOn(tasks.remapJar)

// Loom 把原生库路径写进 launch.cfg，由 dev-launch-injector 在 JVM 启动后才设属性；
// 但 launch.cfg 里的中文路径会被按系统默认编码读成乱码，于是 LWJGL 找不到
// OpenAL/lwjgl 的 dll，游戏整个退回 "No Sound"（放方块、打人都没声音）。
// 所以把原生库复制到一个纯 ASCII 的临时目录，让两边都用这个路径。
val nativesSource = file(".gradle/loom-cache/natives/1.8.9")
val nativesAscii = file("${System.getProperty("java.io.tmpdir")}/poorcatgirl-natives-1.8.9")

val copyNatives by tasks.registering(Sync::class) {
    dependsOn("extractNatives")
    from(nativesSource)
    into(nativesAscii)
}

// launch.cfg 里的路径同样要换成 ASCII 版本，否则 injector 设的
// org.lwjgl.librarypath 会以乱码路径覆盖掉 JVM 参数。
val patchLaunchCfg by tasks.registering {
    dependsOn("generateDLIConfig")
    outputs.upToDateWhen { false }
    doLast {
        val cfg = file(".gradle/loom-cache/launch.cfg")
        if (!cfg.isFile) return@doLast
        val lines = cfg.readLines(Charsets.UTF_8)
        val patched = lines.map { line ->
            val t = line.trimStart()
            when {
                t.startsWith("java.library.path=") -> line.substring(0, line.length - t.length) + "java.library.path=${nativesAscii.absolutePath}"
                t.startsWith("org.lwjgl.librarypath=") -> line.substring(0, line.length - t.length) + "org.lwjgl.librarypath=${nativesAscii.absolutePath}"
                else -> line
            }
        }
        if (patched != lines) {
            cfg.writeText(patched.joinToString("\n") + "\n", Charsets.UTF_8)
            println("launch.cfg native path -> ${nativesAscii.absolutePath}")
        }
    }
}

afterEvaluate {
    tasks.named<JavaExec>("runClient") {
        javaLauncher.set(javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(8))
        })
        dependsOn(copyNatives, patchLaunchCfg)
        jvmArgs(
            "-Djava.library.path=${nativesAscii.absolutePath}",
            "-Dorg.lwjgl.librarypath=${nativesAscii.absolutePath}"
        )
    }
}
