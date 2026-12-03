package com.echo.app.data.ai

import com.echo.app.data.room.EchoSeedData
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GroqAiServiceTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun disabledAiMakesZeroNetworkCalls() = runTest {
        val service = GroqAiService(
            apiKeyProvider = { "test_key" },
            aiEnabledProvider = { false },
            baseUrl = server.url("/openai/v1").toString(),
        )
        val cats = EchoSeedData.starterCategories()
        val result = service.analyzeMemory("Dentist tomorrow", cats)

        assertEquals(0, server.requestCount)
        assertTrue(result.isFallback)
        assertEquals(AiError.Disabled, result.error)
    }

    @Test
    fun verifiesModelAndParsesJsonSuggestion() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "object": "list",
                  "data": [
                    {"id": "whisper-large-v3", "active": true, "input_modalities": ["audio"], "output_modalities": ["transcription"]},
                    {"id": "openai/gpt-oss-20b", "active": true, "input_modalities": ["text"], "output_modalities": ["text"], "supported_features": ["json_mode"]}
                  ]
                }
                """.trimIndent(),
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "choices": [
                    {
                      "message": {
                        "role": "assistant",
                        "content": "{\"category\":\"Events & tasks\",\"importance\":0.91,\"reminderAt\":null}"
                      }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )

        val service = GroqAiService(
            apiKeyProvider = { "test_key" },
            aiEnabledProvider = { true },
            baseUrl = server.url("/openai/v1").toString(),
        )
        val cats = EchoSeedData.starterCategories()
        val suggestion = service.analyzeMemory("Dentist tomorrow at 3pm", cats)

        assertEquals(EchoSeedData.CAT_EVENTS_TASKS, suggestion.categoryId)
        assertEquals(0.91f, suggestion.importance, 0.001f)
        assertEquals(2, server.requestCount)
        val modelsReq = server.takeRequest()
        assertEquals("/openai/v1/models", modelsReq.path)
        assertEquals("Bearer test_key", modelsReq.getHeader("Authorization"))
    }

    @Test
    fun mapsRateLimitAndUnauthorizedProperly() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("Unauthorized"))
        val service401 = GroqAiService(
            apiKeyProvider = { "bad_key" },
            aiEnabledProvider = { true },
            baseUrl = server.url("/openai/v1").toString(),
        )
        val res401 = service401.analyzeMemory("test", EchoSeedData.starterCategories())
        assertEquals(AiError.Unauthorized, res401.error)

        server.enqueue(MockResponse().setResponseCode(429).setBody("Too Many Requests"))
        server.enqueue(MockResponse().setResponseCode(429).setBody("Too Many Requests"))
        val service429 = GroqAiService(
            apiKeyProvider = { "ok_key" },
            aiEnabledProvider = { true },
            baseUrl = server.url("/openai/v1").toString(),
        )
        val res429 = service429.analyzeMemory("test", EchoSeedData.starterCategories())
        assertEquals(AiError.RateLimited, res429.error)
        assertEquals("Echo is busy, try again in a moment", res429.error?.userMessage)
    }

    @Test
    fun streamsSseAnswerForQuestions() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"data":[{"id":"openai/gpt-oss-20b","active":true,"input_modalities":["text"],"output_modalities":["text"],"supported_features":["json_mode"]}]}""",
            ),
        )
        val sseBody = listOf(
            """data: {"choices":[{"delta":{"content":"Your dentist "}}]}""",
            """data: {"choices":[{"delta":{"content":"is Dr. Nair."}}]}""",
            "data: [DONE]",
        ).joinToString("\n") + "\n"

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(sseBody),
        )

        val service = GroqAiService(
            apiKeyProvider = { "test_key" },
            aiEnabledProvider = { true },
            baseUrl = server.url("/openai/v1").toString(),
        )
        val cats = EchoSeedData.starterCategories()
        val mems = EchoSeedData.starterMemories().take(3)
        val events = service.answerQuestion("Who is my dentist?", mems, cats.associateBy { it.id }).toList()

        val completed = events.filterIsInstance<AiStreamEvent.Completed>().single()
        assertEquals("Your dentist is Dr. Nair.", completed.fullText)
    }
}
