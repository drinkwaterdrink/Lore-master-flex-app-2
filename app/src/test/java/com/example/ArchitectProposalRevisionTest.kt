package com.example

import com.example.model.ArchitectMessage
import com.example.model.UniverseProject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchitectProposalRevisionTest {
    @Test
    fun proposalRequiresItsOriginalWorldAndRevision() {
        val world = UniverseProject(id = "original", revision = 4L)
        val message = ArchitectMessage(
            isUser = false,
            text = "Suggested edit",
            proposalProjectId = world.id,
            proposalRevision = world.revision
        )

        assertTrue(message.matchesProposalBase(world))
        assertFalse(message.matchesProposalBase(world.copy(revision = 5L)))
        assertFalse(message.matchesProposalBase(world.copy(id = "different")))
        assertFalse(message.copy(proposalProjectId = null, proposalRevision = null).matchesProposalBase(world))
    }
}
