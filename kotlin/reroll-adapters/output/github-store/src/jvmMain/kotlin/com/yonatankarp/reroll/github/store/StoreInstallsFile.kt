package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.InstalledFrom
import com.yonatankarp.reroll.application.port.output.StoreInstalls
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * What was installed from the stores, kept in [file], one `<package> <owner/name> <sha256>` a line. A file that is
 * missing or cannot be read keeps nothing, and a line that cannot be read is passed over, a package kept twice taking
 * its last line, so the Store still opens. It is written whole beside itself first, then moved into place, so a write
 * cut short leaves what was kept as it was.
 */
class StoreInstallsFile(private val file: Path) : StoreInstalls {
    override fun installed(): Map<PackageId, InstalledFrom> = try {
        Files.readAllLines(file).mapNotNull(::recordOf).toMap()
    } catch (_: IOException) {
        emptyMap()
    }

    override fun keep(pkg: PackageId, repo: StoreRepo, sha256: String) {
        val kept = installed() + (pkg to InstalledFrom(repo, sha256))
        file.parent?.let(Files::createDirectories)
        val writing = file.resolveSibling("${file.fileName}.writing")
        Files.write(writing, kept.map { (id, from) -> "${id.value} ${from.repo.value} ${from.sha256}" })
        Files.move(writing, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun recordOf(line: String): Pair<PackageId, InstalledFrom>? {
        val fields = line.trim().split(' ')
        if (fields.size != FIELDS) return null
        val (pkg, repo, sha256) = fields
        return (PackageId.parse(pkg) ?: return null) to InstalledFrom(StoreRepo.parse(repo) ?: return null, sha256)
    }
}

private const val FIELDS = 3
