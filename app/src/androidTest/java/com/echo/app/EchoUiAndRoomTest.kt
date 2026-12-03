package com.echo.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.echo.app.core.theme.EchoTheme
import com.echo.app.data.room.EchoDatabase
import com.echo.app.data.room.EchoSeedData
import com.echo.app.data.room.MemoryType
import com.echo.app.features.onboarding.OnboardingScreen
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EchoUiAndRoomTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingCollectsNameAndInvokesComplete() {
        var submittedName: String? = null
        composeRule.setContent {
            EchoTheme(reducedGlassOverride = true) {
                OnboardingScreen(onComplete = { submittedName = it })
            }
        }

        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithContentDescription("Display name").performTextInput("Siva")
        composeRule.onNodeWithText("Get Started").assertIsDisplayed().performClick()

        assertEquals("Siva", submittedName)
    }

    @Test
    fun roomInMemoryCategoryDeleteAndUndoTransactionWorks() = runTest {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            EchoDatabase::class.java,
        ).allowMainThreadQueries().build()

        try {
            val dao = db.echoDao()
            val cats = EchoSeedData.starterCategories()
            val mems = EchoSeedData.starterMemories()
            dao.insertCategories(cats)
            dao.insertMemories(mems)

            val snapshot = dao.deleteCategoryWithSnapshot(EchoSeedData.CAT_EVENTS_TASKS)
            assertTrue(snapshot != null && snapshot.memories.isNotEmpty())
            assertTrue(dao.getMemoriesByCategorySync(EchoSeedData.CAT_EVENTS_TASKS).isEmpty())

            dao.restoreCategorySnapshot(snapshot!!)
            assertEquals(
                snapshot.memories.size,
                dao.getMemoriesByCategorySync(EchoSeedData.CAT_EVENTS_TASKS).size,
            )

            // Verify task-only restore rule at Room DAO level
            val eventMem = mems.first { it.type == MemoryType.EVENT && it.completedAt != null }
            assertFalse(dao.restoreTaskMemory(eventMem.id))

            val taskMem = mems.first { it.type == MemoryType.TASK && it.completedAt != null }
            assertTrue(dao.restoreTaskMemory(taskMem.id))
            assertNull(dao.getMemoryById(taskMem.id)?.completedAt)
        } finally {
            db.close()
        }
    }
}
