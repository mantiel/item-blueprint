plugins {
    `java-library`
    `maven-publish`
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])

            artifactId = project.name
            groupId = project.group.toString()
            version = project.version.toString()

        }
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT")
    api("org.spongepowered:configurate-yaml:4.2.0")
}

java.toolchain.languageVersion.set(JavaLanguageVersion.of(21))