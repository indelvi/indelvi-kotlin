// Where docs/agents/synced.json lists this file, it is a copy. Change it at the source, not in place.

import org.codehaus.mojo.animal_sniffer.ClassListBuilder
import org.codehaus.mojo.animal_sniffer.SignatureChecker
import org.codehaus.mojo.animal_sniffer.logging.Logger
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Fails if a class uses part of the Java library that the oldest supported version of Android lacks. */
@CacheableTask
abstract class CheckAndroidApi : DefaultTask() {
    @get:Classpath
    abstract val classes: ConfigurableFileCollection

    /** Libraries that the classes use, whose own calls are not checked. */
    @get:Classpath
    abstract val libraries: ConfigurableFileCollection

    /** The classes and members of one version of Android. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val signature: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val log = ErrorLogger()
        val known = ClassListBuilder(log).apply { (libraries + classes).filter { it.exists() }.forEach(::process) }
        val checker = signature.singleFile.inputStream().use { SignatureChecker(it, known.packages, log) }
        checker.setSourcePath(emptyList())
        classes.filter { it.exists() }.forEach(checker::process)
        if (checker.isSignatureBroken) {
            throw GradleException("Android does not have:\n" + log.errors.joinToString("\n"))
        }
    }

    private class ErrorLogger : Logger {
        val errors = mutableListOf<String>()

        override fun info(message: String) = Unit

        override fun info(
            message: String,
            t: Throwable?,
        ) = Unit

        override fun debug(message: String) = Unit

        override fun debug(
            message: String,
            t: Throwable?,
        ) = Unit

        override fun warn(message: String) = Unit

        override fun warn(
            message: String,
            t: Throwable?,
        ) = Unit

        override fun error(message: String) {
            errors += message
        }

        override fun error(
            message: String,
            t: Throwable?,
        ) = error(message)
    }
}
