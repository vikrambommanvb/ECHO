package com.echo.app.features.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeQuestionDetectionTest {

    @Test
    fun detectsQuestionsWithAndWithoutQuestionMark() {
        assertTrue(HomeViewModel.looksLikeQuestion("Who is my dentist?"))
        assertTrue(HomeViewModel.looksLikeQuestion("what is my dentist appointment"))
        assertTrue(HomeViewModel.looksLikeQuestion("when is dinner with Maya"))
        assertTrue(HomeViewModel.looksLikeQuestion("how much water did I drink"))
        assertTrue(HomeViewModel.looksLikeQuestion("Tell me about my passport"))
        assertTrue(HomeViewModel.looksLikeQuestion("Dentist time?"))

        assertFalse(HomeViewModel.looksLikeQuestion("Buy oat milk tomorrow"))
        assertFalse(HomeViewModel.looksLikeQuestion("Meeting with Arjun at 5pm"))
    }
}
