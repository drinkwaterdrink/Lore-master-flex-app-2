package com.example

import com.example.data.UniversalExporter
import com.example.model.UniversalExportTarget
import com.example.model.UniverseProject
import com.example.viewmodel.PreparedUniversalExport
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreparedUniversalExportTest {
    @Test
    fun preparedExportMatchesOnlyItsWorldAndLorebookRevision() {
        val world = UniverseProject(id = "harbor")
        val prepared = PreparedUniversalExport(
            world,
            UniversalExporter.export(world.lorebook, UniversalExportTarget.SILLYTAVERN_V2_DICT)
        )

        assertTrue(prepared.matches(world.copy()))
        assertFalse(prepared.matches(null))
        assertFalse(prepared.matches(world.copy(id = "another-world")))
        assertFalse(prepared.matches(world.copy(revision = world.revision + 1)))
        assertFalse(prepared.matches(world.copy(lorebook = world.lorebook.copy(name = "New name"))))
    }
}
