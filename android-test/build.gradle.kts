import com.android.build.api.artifact.SingleArtifact
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes
import org.objectweb.asm.commons.ClassRemapper
import org.objectweb.asm.commons.Remapper
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// An app that runs the tests of the libraries on Android, and uses the libraries after R8 has shrunk them.
// Start a device or an emulator, then run `./gradlew -p android-test testOnAndroid` in the root folder.

buildscript {
    dependencies {
        // Otherwise the Android plugin brings its own version.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.indelvi.androidtest"
    compileSdk = 36
    defaultConfig {
        minSdk = 29
        targetSdk = 36
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs["debug"]
        }
    }
    packaging {
        // Several libraries have files with these names.
        resources.excludes += listOf("META-INF/*", "META-INF/versions/**")
    }
    lint {
        checkReleaseBuilds = false
    }
}

kotlin {
    jvmToolchain(17)
}

val libraries =
    file("..").listFiles { folder -> folder != projectDir && folder.resolve("src/test/kotlin").isDirectory }!!.sorted()
val testClasses = files(libraries.map { it.resolve("build/classes/kotlin/test") })

val renameTests =
    tasks.register<RenameTests>("renameTests") {
        dependsOn(libraries.map { gradle.includedBuild("libraries").task(":${it.name}:testClasses") })
        classes.from(testClasses)
        renamed = layout.buildDirectory.file("renamed-tests.jar")
    }

dependencies {
    implementation("com.indelvi:indelvi-observations")
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(files(renameTests))
    libraries.forEach { debugImplementation("com.indelvi:${it.name}") }
    debugImplementation(kotlin("test-junit5"))
    debugImplementation(platform(libs.junit.bom))
    debugImplementation(libs.junit.jupiter)
}

val testOnAndroid =
    tasks.register<TestOnAndroid>("testOnAndroid") {
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        description = "Runs the tests of the libraries, and an app that R8 has shrunk, on the connected device."
        adb = androidComponents.sdkComponents.adb
        app = android.namespace
        tests =
            libraries
                .flatMap { library ->
                    val source = library.resolve("src/test/kotlin")
                    source
                        .walk()
                        .filter { it.extension == "kt" && "@Test" in it.readText() }
                        .map { it.relativeTo(source).path }
                }.map { it.removeSuffix(".kt").replace(File.separatorChar, '.') }
        testData.from(file("../test-data"))
    }

androidComponents {
    onVariants { variant ->
        val apk = variant.artifacts.get(SingleArtifact.APK)
        testOnAndroid.configure { if (variant.name == "debug") debugApk = apk else releaseApk = apk }
    }
}

/** Replaces the spaces in the names of tests, which Android 10 does not allow in a name. */
@CacheableTask
abstract class RenameTests : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val classes: ConfigurableFileCollection

    @get:OutputFile
    abstract val renamed: RegularFileProperty

    @TaskAction
    fun rename() {
        val names =
            object : Remapper(Opcodes.ASM9) {
                override fun map(internalName: String) = internalName.replace(' ', '_')

                override fun mapMethodName(
                    owner: String,
                    name: String,
                    descriptor: String,
                ) = name.replace(' ', '_')
            }
        ZipOutputStream(renamed.get().asFile.outputStream()).use { jar ->
            for (file in classes.asFileTree.filter { it.extension == "class" }.sorted()) {
                val reader = ClassReader(file.readBytes())
                val writer = ClassWriter(0)
                reader.accept(ClassRemapper(writer, names), 0)
                jar.putNextEntry(ZipEntry("${names.map(reader.className)}.class"))
                jar.write(writer.toByteArray())
            }
        }
    }
}

@UntrackedTask(because = "The device can change.")
abstract class TestOnAndroid : DefaultTask() {
    @get:InputFile
    abstract val adb: RegularFileProperty

    @get:InputDirectory
    abstract val debugApk: DirectoryProperty

    @get:InputDirectory
    abstract val releaseApk: DirectoryProperty

    @get:InputFiles
    abstract val testData: ConfigurableFileCollection

    @get:Input
    abstract val app: Property<String>

    @get:Input
    abstract val tests: ListProperty<String>

    @get:Inject
    abstract val exec: ExecOperations

    @TaskAction
    fun test() {
        val app = app.get()
        val android = adb("shell", "getprop", "ro.build.version.release").trim()
        // The tests read their data from ../test-data, so they need a folder beside it.
        val folder = "/data/local/tmp/$app"
        adb("shell", "rm -rf $folder && mkdir -p $folder/tests")
        testData.filter { it.exists() }.forEach { adb("push", it.path, "$folder/") }
        adb("push", debugApk.apk(), "$folder/tests.apk")
        val command = "CLASSPATH=../tests.apk app_process . $app.LibraryTestsKt"
        val results = adb("shell", "cd $folder/tests && $command ${tests.get().joinToString(" ")}")
        adb("shell", "rm -rf $folder")
        logger.lifecycle("Android $android\n$results")
        if ("All tests passed." !in results) throw GradleException("The tests failed on Android $android.")

        adb("install", "-r", releaseApk.apk())
        val result = adb("shell", "am", "instrument", "-w", "$app/.AppTest")
        adb("uninstall", app)
        if ("INSTRUMENTATION_RESULT: result=passed" !in result) throw GradleException("The shrunk app failed:\n$result")
        logger.lifecycle("The shrunk app passed.")
    }

    private fun DirectoryProperty.apk() = get().asFileTree.single { it.extension == "apk" }.path

    private fun adb(vararg arguments: String): String {
        val output = ByteArrayOutputStream()
        val result =
            exec.exec {
                commandLine(adb.get().asFile.path, *arguments)
                standardOutput = output
                errorOutput = output
                isIgnoreExitValue = true
            }
        if (result.exitValue != 0) throw GradleException("adb ${arguments.first()} failed:\n$output")
        return output.toString()
    }
}
