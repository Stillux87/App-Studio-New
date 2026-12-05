package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.GeminiProfessorService
import com.example.data.media.DidacticMemoryStore
import com.example.data.media.LocalConceptMapStore
import com.example.data.media.LocalQuizStore
import com.example.data.media.MasteryLevel
import com.example.data.media.SchematicRow
import com.example.data.media.SourcePageStore
import com.example.data.media.VisualHotspot
import com.example.data.media.VisualPageAnalysis
import com.example.data.media.VisualStudyStore
import com.example.data.model.ConceptEdge
import com.example.data.model.ConceptNode
import com.example.data.model.ExerciseItem
import com.example.data.model.ExerciseType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class MondoProfessoreCoreTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun parseCleanJson_handlesMarkdownFencesAndSurroundingText() {
        val service = GeminiProfessorService()
        val noisy = """
            Ecco il JSON richiesto:
            ```json
            {"title": "Gli Antichi Egizi", "count": 4}
            ```
            Buono studio!
        """.trimIndent()
        val parsed = service.parseCleanJson(noisy)
        assertEquals("Gli Antichi Egizi", parsed.getString("title"))
        assertEquals(4, parsed.getInt("count"))
    }

    @Test
    fun localStores_deleteWorldIsStrictlyIsolatedAndPreservesOtherWorldsAndAvatar() = runTest {
        val worldA = "world_storia_a"
        val worldB = "world_scienze_b"

        // Global avatar file that must NEVER be deleted when deleting a world
        val avatarFile = File(context.filesDir, "child_profile_avatar.jpg")
        avatarFile.writeBytes(byteArrayOf(1, 2, 3, 4))

        // Populate all 4 local stores for both worlds
        LocalQuizStore.saveCategoryExercises(
            context, worldA, ExerciseType.TRUE_FALSE,
            listOf(ExerciseItem(id = "qA", type = ExerciseType.TRUE_FALSE, prompt = "Domanda A", expectedAnswer = "Vero"))
        )
        LocalQuizStore.saveCategoryExercises(
            context, worldB, ExerciseType.TRUE_FALSE,
            listOf(ExerciseItem(id = "qB", type = ExerciseType.TRUE_FALSE, prompt = "Domanda B", expectedAnswer = "Falso"))
        )

        val sampleNodes = listOf(
            ConceptNode(id = "n0", label = "Radice", tier = 0, parentId = ""),
            ConceptNode(id = "n1", label = "Ramo 1", tier = 1, parentId = "n0"),
            ConceptNode(id = "n2", label = "Sotto 1", tier = 2, parentId = "n1"),
            ConceptNode(id = "n3", label = "Foglia 1", tier = 3, parentId = "n2")
        )
        val sampleEdges = listOf(
            ConceptEdge("n0", "n1", "comprende"),
            ConceptEdge("n1", "n2", "approfondisce"),
            ConceptEdge("n2", "n3", "dettaglio")
        )
        LocalConceptMapStore.saveMap(context, worldA, sampleNodes, sampleEdges)
        LocalConceptMapStore.saveMap(context, worldB, sampleNodes, sampleEdges)

        val sampleVisual = VisualPageAnalysis(
            pageNumber = 1,
            illustrationTitle = "Il Ciclo dell'Acqua",
            schematicSummary = listOf(SchematicRow("Evaporazione", "Il sole scalda l'acqua")),
            hotspots = listOf(
                VisualHotspot("hs1", 1, 0.3f, 0.4f, "Nuvole", "Condensazione del vapore")
            )
        )
        VisualStudyStore.saveAnalysis(context, worldA, sampleVisual)
        VisualStudyStore.saveAnalysis(context, worldB, sampleVisual)
        SourcePageStore.saveWorldCoverImage(context, worldA, byteArrayOf(9, 8, 7))
        SourcePageStore.saveWorldCoverImage(context, worldB, byteArrayOf(6, 5, 4))

        // Delete ONLY worldA
        SourcePageStore.deletePagesForWorld(context, worldA)
        SourcePageStore.deleteWorldCoverImage(context, worldA)
        LocalQuizStore.deleteForWorld(context, worldA)
        LocalConceptMapStore.deleteForWorld(context, worldA)
        VisualStudyStore.deleteForWorld(context, worldA)

        // Assert worldA is completely gone
        assertTrue(LocalQuizStore.loadAllLocalExercises(context, worldA).isEmpty())
        assertNull(LocalConceptMapStore.loadMap(context, worldA))
        assertNull(VisualStudyStore.loadAnalysis(context, worldA, 1))
        assertTrue(!SourcePageStore.hasWorldCoverImage(context, worldA))

        // Assert worldB and global child avatar are 100% untouched!
        assertEquals(1, LocalQuizStore.loadAllLocalExercises(context, worldB)[ExerciseType.TRUE_FALSE]?.size)
        assertEquals(4, LocalConceptMapStore.loadMap(context, worldB)?.first?.size)
        assertNotNull(VisualStudyStore.loadAnalysis(context, worldB, 1))
        assertTrue(SourcePageStore.hasWorldCoverImage(context, worldB))
        assertTrue(avatarFile.exists())
    }

    @Test
    fun visualStudyStore_copyToNewWorldPreservesOldPageAnalyses() = runTest {
        val oldId = "world_old_1"
        val newId = "world_new_2"
        val analysis = VisualPageAnalysis(
            pageNumber = 2,
            illustrationTitle = "Piramidi di Giza",
            schematicSummary = listOf(SchematicRow("Tombe", "Costruite per i faraoni"))
        )
        VisualStudyStore.saveAnalysis(context, oldId, analysis)
        VisualStudyStore.copyToNewWorld(context, oldId, newId)

        val copied = VisualStudyStore.loadAnalysis(context, newId, 2)
        assertNotNull(copied)
        assertEquals("Piramidi di Giza", copied?.illustrationTitle)
    }

    @Test
    fun didacticMemoryStore_tracksMasteryProgressionErrorsAndWorldDeletion() = runTest {
        val w1 = "world_math_1"
        val w2 = "world_hist_2"

        // First mistake -> stays DA_IMPARARE and records recurring error
        DidacticMemoryStore.recordOutcome(context, w1, "Matematica", "Le Frazioni", gradeTen = 3, mistakeNote = "Confonde numeratore e denominatore")
        var all = DidacticMemoryStore.loadAll(context)
        val rec1 = all.first { it.topicTitle == "Le Frazioni" }
        assertEquals(MasteryLevel.DA_IMPARARE, rec1.masteryLevel)
        assertTrue(rec1.recurringErrors.any { it.contains("numeratore") })

        // Repeated high scores -> advances mastery level progressively
        DidacticMemoryStore.recordOutcome(context, w1, "Matematica", "Le Frazioni", gradeTen = 9)
        DidacticMemoryStore.recordOutcome(context, w1, "Matematica", "Le Frazioni", gradeTen = 10)
        all = DidacticMemoryStore.loadAll(context)
        val rec1Up = all.first { it.topicTitle == "Le Frazioni" }
        assertTrue(rec1Up.masteryLevel.levelNum >= 3)

        // Add topic in another world and delete only w1
        DidacticMemoryStore.recordOutcome(context, w2, "Storia", "Gli Egizi", gradeTen = 8)
        DidacticMemoryStore.deleteForWorld(context, w1)
        val remaining = DidacticMemoryStore.loadAll(context)
        assertTrue(remaining.none { it.worldId == w1 })
        assertTrue(remaining.any { it.worldId == w2 && it.topicTitle == "Gli Egizi" })

        val digest = DidacticMemoryStore.buildProfessorMemoryPromptDigest(remaining, "Storia")
        assertTrue(digest.contains("MEMORIA DIDATTICA"))
    }
}
