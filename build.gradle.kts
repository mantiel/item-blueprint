plugins {
    `java-library`
    `maven-publish`
}

val libraryDescription = providers.gradleProperty("description")
    .orElse("A config-driven, extensible library for building customizable items on the Bukkit API.")
    .get()

group = providers.gradleProperty("group").orElse("team.bytephoria").get()
version = providers.gradleProperty("version").orElse("0.0.0-SNAPSHOT").get()
description = libraryDescription

val githubRepository = "Bytephoria/item-blueprint"

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])

            artifactId = project.name
            groupId = project.group.toString()
            version = project.version.toString()

            pom {
                name.set(project.name)
                description.set(libraryDescription)
                url.set("https://github.com/$githubRepository")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set("bytephoria")
                        name.set("Bytephoria")
                        url.set("https://bytephoria.team")
                    }
                }
                scm {
                    connection.set("scm:git:git://github.com/$githubRepository.git")
                    developerConnection.set("scm:git:ssh://github.com/$githubRepository.git")
                    url.set("https://github.com/$githubRepository")
                }
            }
        }
    }
    repositories {
        maven {
            name = "Bytephoria"
            url = uri("https://repo.bytephoria.team/releases")
            credentials {
                username = providers.environmentVariable("BYTEPHORIA_REPO_USERNAME").orNull
                password = providers.environmentVariable("BYTEPHORIA_REPO_PASSWORD").orNull
            }
        }
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT")
    compileOnly("org.jetbrains:annotations:26.0.1")
    api("org.spongepowered:configurate-yaml:4.2.0")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.3")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v1.21:4.15.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    withSourcesJar()
    withJavadocJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-processing", "-Xlint:-serial"))
}

tasks.test {
    useJUnitPlatform()
}
