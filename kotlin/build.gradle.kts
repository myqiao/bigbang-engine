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
    mainClass = "examples.Ex01Kt"
}

// 每个例题一个启动任务：gradle ex01 / gradle ex02 …
// 任务从 src/main/kotlin/examples 下的 ExNN.kt 文件自动生成，约定：入口类是 examples.ExNNKt
file("src/main/kotlin/examples").listFiles { f: File -> f.isFile && f.name.matches(Regex("Ex\\d{2}\\.kt")) }?.forEach { file ->
    val n = file.name.removePrefix("Ex").removeSuffix(".kt")
    tasks.register<JavaExec>("ex$n") {
        group = "run"
        description = "运行例 $n"
        classpath = sourceSets.main.get().output + configurations.runtimeClasspath.get()
        mainClass = "examples.Ex${n}Kt"
    }
}
