import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
}

group = providers.gradleProperty("quvenGlass.group").get()
version = providers.gradleProperty("quvenGlass.version").get()

/**
 * Writes what the library leaves in every application that takes it: its licence, whose notice has to go with each copy, and its
 * version. They have names of their own because an application's build drops a `META-INF/LICENSE`.
 */
@CacheableTask
abstract class WriteNotice : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val licence: RegularFileProperty

    @get:Input
    abstract val libraryVersion: Property<String>

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun write() {
        val folder = output.dir("META-INF").get().asFile
        licence.get().asFile.copyTo(folder.resolve("tv.quven.glass/LICENSE"), overwrite = true)
        folder.resolve("tv.quven.glass_glass.version").writeText(libraryVersion.get() + "\n")
    }
}

val writeNotice = tasks.register<WriteNotice>("writeNotice") {
    licence = rootProject.layout.projectDirectory.file("LICENSE")
    libraryVersion = project.version.toString()
}

androidComponents {
    onVariants { it.sources.resources?.addGeneratedSourceDirectory(writeNotice, WriteNotice::output) }
}

android {
    namespace = "tv.quven.glass"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }
    buildFeatures {
        compose = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

kotlin {
    explicitApi()
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.ui.graphics)
    api(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.activity.compose)

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = project.group.toString()
            artifactId = "glass"
            version = project.version.toString()
            afterEvaluate { from(components["release"]) }
            pom {
                name = "Quven Glass"
                description = "A Liquid Glass material for Jetpack Compose."
                licenses {
                    license {
                        name = "MIT License"
                        url = "https://spdx.org/licenses/MIT.html"
                    }
                }
            }
        }
    }
    repositories {
        maven {
            name = "quven"
            url = uri(rootProject.file(providers.gradleProperty("quvenGlass.repository").get()))
        }
    }
}
