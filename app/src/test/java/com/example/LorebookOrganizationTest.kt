package com.example

import com.example.domain.LorebookOrganization
import com.example.domain.OrganizationFolder
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.UniverseProject
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class LorebookOrganizationTest {
    private val scene = STEntry(uid = 4, comment = "[NPC] Arrival", content = "The cast enters the courtyard.",
        folder = "Imported", key = listOf("arrival"), group = "alternate arrivals", order = 70)
    private val place = STEntry(uid = 5, comment = "Courtyard", content = "The courtyard links two towers.")
    private val project = UniverseProject(lorebook = STLorebookRoot(entries = listOf(scene, place)))

    private fun row(entry: STEntry, folder: OrganizationFolder) = JSONObject()
        .put("uid", entry.uid).put("folder", folder.name)
        .put("quote", entry.content).put("reason", "Primary purpose")

    private fun response(vararg rows: JSONObject) = JSONObject().put("suggestions", JSONArray(rows.toList()))

    @Test fun acceptingOneOrSeveralPreservesEntrySettingsAndOrder() {
        val rows = response(row(scene, OrganizationFolder.SCENES), row(place, OrganizationFolder.PLACES))
        val proposals = LorebookOrganization.parse(rows, project.lorebook.entries)
        val one = LorebookOrganization.apply(project, proposals.take(1))
        assertEquals(listOf(scene.copy(folder = "Scenes & Events"), place), one.lorebook.entries)
        val both = LorebookOrganization.apply(project, proposals)
        assertEquals(listOf(scene.copy(folder = "Scenes & Events"), place.copy(folder = "Places")), both.lorebook.entries)
        assertEquals(emptyList<Any>(), LorebookOrganization.parse(rows, both.lorebook.entries))
    }

    @Test fun invalidOrAmbiguousProposalsCannotBeApplied() {
        val valid = row(scene, OrganizationFolder.SCENES)
        val proposals = LorebookOrganization.parse(response(valid), listOf(scene))
        val edited = project.copy(lorebook = project.lorebook.copy(entries = listOf(scene.copy(content = "Updated"), place)))
        assertEquals(edited, LorebookOrganization.apply(edited, proposals))
        assertThrows(IllegalArgumentException::class.java) {
            LorebookOrganization.parse(response(valid, valid), listOf(scene))
        }
        assertThrows(IllegalArgumentException::class.java) {
            LorebookOrganization.parse(response(valid.put("quote", "Fabricated")), listOf(scene))
        }
        assertThrows(IllegalStateException::class.java) {
            LorebookOrganization.parse(response(valid), listOf(scene, scene))
        }
    }
}
