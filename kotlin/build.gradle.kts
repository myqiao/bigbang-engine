plugins {
    kotlin("jvm") version "2.5.0"
    application
}

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(27)
}

application {
    // 仅用于打包分发（installDist）；日常运行用下面的 exNN 任务
    mainClass = "ex01.Rei01Kt"
}

// 每个例题一个启动任务：gradle ex01 / gradle ex02 …
// 任务从 src/main/kotlin/exNN 目录自动生成，约定：目录 exNN 的入口类是 ReiNN
file("src/main/kotlin").listFiles { f: File -> f.isDirectory && f.name.matches(Regex("ex\\d{2}")) }?.forEach { dir ->
    val n = dir.name.removePrefix("ex")
    tasks.register<JavaExec>("ex$n") {
        group = "run"
        description = "运行例 $n（${dir.name}）"
        classpath = sourceSets.main.get().output + configurations.runtimeClasspath.get()
        mainClass = "${dir.name}.Rei${n}Kt"
    }
}
