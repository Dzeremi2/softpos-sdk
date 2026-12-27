import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.bundling.Jar
import org.gradle.plugins.signing.SigningExtension

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.dokka) apply false
}

val libraryGroup = "io.github.dzeremi2.softpos"
val libraryVersion = providers.gradleProperty("releaseVersion").orElse("0.1.0").get()
val projectUrl = "https://github.com/Dzeremi2/softpos-sdk"
val publishableModules = setOf("core", "nfc-mock", "auth-mock")
val moduleDescriptions = mapOf(
    "core" to "Pure Kotlin payment transaction core for SoftPOS devices",
    "nfc-mock" to "Mock NfcPort adapter for the SoftPOS SDK",
    "auth-mock" to "Mock AuthorizationPort adapter for the SoftPOS SDK",
)

val centralRepositoryUrl = providers.gradleProperty("centralRepositoryUrl")
    .orElse("https://ossrh-staging-api.central.sonatype.com/service/local/staging/deploy/maven2/")
val centralUsername = providers.environmentVariable("MAVEN_CENTRAL_USERNAME")
    .orElse(providers.gradleProperty("mavenCentralUsername"))
    .orNull
val centralPassword = providers.environmentVariable("MAVEN_CENTRAL_PASSWORD")
    .orElse(providers.gradleProperty("mavenCentralPassword"))
    .orNull
val signingKey = providers.environmentVariable("SIGNING_KEY")
    .orElse(providers.gradleProperty("signingKey"))
    .orNull
    ?.takeIf { it.isNotBlank() }
val signingPassword = providers.environmentVariable("SIGNING_PASSWORD")
    .orElse(providers.gradleProperty("signingPassword"))
    .orNull
    // Must stay non-null: with a null password Gradle 8.11 configures no
    // signatory at all when the key is unprotected (an empty string works).
    .orEmpty()

subprojects {
    group = libraryGroup
    version = libraryVersion

    if (name !in publishableModules) {
        return@subprojects
    }

    val moduleProject = this
    pluginManager.apply("maven-publish")
    pluginManager.apply("signing")

    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        val moduleDescription = moduleDescriptions.getValue(moduleProject.name)
        moduleProject.extensions.configure<JavaPluginExtension> {
            withSourcesJar()
        }
        val dokkaJavadocJar = moduleProject.tasks.register<Jar>("dokkaJavadocJar") {
            group = "documentation"
            description = "Assembles the Dokka HTML documentation into a javadoc jar."
            dependsOn("dokkaGeneratePublicationHtml")
            archiveClassifier.set("javadoc")
            from(moduleProject.layout.buildDirectory.dir("dokka/html"))
        }
        moduleProject.extensions.configure<PublishingExtension> {
            publications {
                create<MavenPublication>("maven") {
                    from(components["java"])
                    artifact(dokkaJavadocJar) {
                        classifier = "javadoc"
                    }
                    pom {
                        name.set("SoftPOS SDK ${moduleProject.name}")
                        description.set(moduleDescription)
                        url.set(projectUrl)
                        inceptionYear.set("2026")
                        licenses {
                            license {
                                name.set("Apache License, Version 2.0")
                                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                                distribution.set("repo")
                            }
                        }
                        developers {
                            developer {
                                id.set("Dzeremi2")
                                name.set("Tomáš Fikar")
                                email.set("tomas.fikar1@gmail.com")
                                url.set("https://github.com/Dzeremi2")
                            }
                        }
                        scm {
                            connection.set("scm:git:git://github.com/Dzeremi2/softpos-sdk.git")
                            developerConnection.set("scm:git:ssh://git@github.com/Dzeremi2/softpos-sdk.git")
                            url.set(projectUrl)
                        }
                        issueManagement {
                            system.set("GitHub Issues")
                            url.set("$projectUrl/issues")
                        }
                    }
                }
            }
            repositories {
                maven {
                    name = "CentralPortal"
                    url = uri(centralRepositoryUrl.get())
                    if (centralUsername != null && centralPassword != null) {
                        credentials {
                            username = centralUsername
                            password = centralPassword
                        }
                    }
                }
            }
        }
        val publishingExtension = moduleProject.extensions.getByType<PublishingExtension>()
        moduleProject.extensions.configure<SigningExtension> {
            if (signingKey != null) {
                useInMemoryPgpKeys(signingKey, signingPassword)
                sign(publishingExtension.publications)
            }
        }
    }
}
