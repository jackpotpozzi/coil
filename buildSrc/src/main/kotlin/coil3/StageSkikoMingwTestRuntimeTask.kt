package coil3

import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

abstract class StageSkikoMingwTestRuntimeTask @Inject constructor() : DefaultTask() {

    init {
        outputs.upToDateWhen { false }
    }

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val runtimeJars: ConfigurableFileCollection

    @get:Internal
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val archiveOperations: ArchiveOperations

    @get:Inject
    abstract val fileSystemOperations: FileSystemOperations

    @TaskAction
    fun stage() {
        val targetDir = outputDir.get().asFile
        targetDir.mkdirs()
        for (jarFile in runtimeJars.files) {
            if (!jarFile.isFile) continue
            fileSystemOperations.copy {
                from(archiveOperations.zipTree(jarFile)) {
                    include("*.dll", "*.dat")
                }
                into(targetDir)
            }
        }
    }
}
