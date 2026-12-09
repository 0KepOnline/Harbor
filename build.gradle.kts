plugins {
    id("java")
}

group = "net.scenariopla"
version = "1.0.1"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    compileOnly(files("libs/craftbukkit-1.5.2-R1.0.jar"))
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(8)
    options.compilerArgs.add("-Xlint:-options")
}

tasks.jar {
    archiveBaseName.set(rootProject.name)
    manifest {
        attributes (
            "Build-Jdk-Spec" to "8",
            "Implementation-Title" to rootProject.name,
            "Specification-Title" to rootProject.name,
            "Implementation-Version" to project.version,
            "Specification-Version" to project.version
        )
    }
}

tasks.test {
    useJUnitPlatform()
}
