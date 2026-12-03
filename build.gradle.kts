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
    // 40 个例题各有自己的 main，默认跑例 1，其余：
    //   gradle run -PmainClass=ex02.Rei02Kt
    mainClass = providers.gradleProperty("mainClass").orElse("ex01.Rei01Kt")
}
