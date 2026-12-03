package com.echo.app.data.room

import com.echo.app.core.utils.SphericalPlacement

object EchoSeedData {
    const val CAT_EVENTS_TASKS = "cat_events_tasks"
    const val CAT_IDEAS_THOUGHTS = "cat_ideas_thoughts"
    const val CAT_WORK_STUDY = "cat_work_study"
    const val CAT_PERSONAL = "cat_personal"

    fun starterCategories(nowMs: Long = System.currentTimeMillis()): List<CategoryEntity> {
        return listOf(
            CategoryEntity(
                id = CAT_EVENTS_TASKS,
                name = "Events & tasks",
                iconKey = "calendar",
                isDefault = true,
                createdAt = nowMs - 14 * DAY_MS,
                updatedAt = nowMs - 2 * HOUR_MS,
            ),
            CategoryEntity(
                id = CAT_IDEAS_THOUGHTS,
                name = "Ideas & thoughts",
                iconKey = "bulb",
                isDefault = true,
                createdAt = nowMs - 14 * DAY_MS,
                updatedAt = nowMs - 5 * HOUR_MS,
            ),
            CategoryEntity(
                id = CAT_WORK_STUDY,
                name = "Work & study",
                iconKey = "briefcase",
                isDefault = true,
                createdAt = nowMs - 14 * DAY_MS,
                updatedAt = nowMs - 8 * HOUR_MS,
            ),
            CategoryEntity(
                id = CAT_PERSONAL,
                name = "Personal",
                iconKey = "heart",
                isDefault = true,
                createdAt = nowMs - 14 * DAY_MS,
                updatedAt = nowMs - 1 * DAY_MS,
            ),
        )
    }

    fun starterMemories(nowMs: Long = System.currentTimeMillis()): List<MemoryEntity> {
        fun mem(
            id: String,
            type: MemoryType,
            title: String,
            content: String,
            categoryId: String,
            importance: Float,
            createdOffsetMs: Long,
            dueOffsetMs: Long? = null,
            completedOffsetMs: Long? = null,
        ): MemoryEntity {
            val pos = SphericalPlacement.computePosition(id, importance)
            return MemoryEntity(
                id = id,
                type = type,
                title = title,
                content = content,
                audioPath = null,
                audioDurationMs = 0L,
                imageUri = null,
                categoryId = categoryId,
                importance = importance,
                posX = pos.x,
                posY = pos.y,
                posZ = pos.z,
                createdAt = nowMs + createdOffsetMs,
                dueAt = dueOffsetMs?.let { nowMs + it },
                completedAt = completedOffsetMs?.let { nowMs + it },
            )
        }

        return listOf(
            // Events & tasks (active + completed)
            mem(
                id = "seed_01",
                type = MemoryType.EVENT,
                title = "Dentist checkup with Dr. Nair",
                content = "Routine cleaning and checkup at Clinic on 4th Cross. Bring insurance card.",
                categoryId = CAT_EVENTS_TASKS,
                importance = 0.92f,
                createdOffsetMs = -2 * DAY_MS,
                dueOffsetMs = 3 * HOUR_MS,
            ),
            mem(
                id = "seed_02",
                type = MemoryType.TASK,
                title = "Renew passport application documents",
                content = "Scan utility bill and verify photo dimensions before Friday slot.",
                categoryId = CAT_EVENTS_TASKS,
                importance = 0.88f,
                createdOffsetMs = -3 * DAY_MS,
                dueOffsetMs = 5 * HOUR_MS,
            ),
            mem(
                id = "seed_03",
                type = MemoryType.TASK,
                title = "Pick up espresso beans and oat milk",
                content = "Medium roast single-origin bag from Blue Tokai on the way home.",
                categoryId = CAT_EVENTS_TASKS,
                importance = 0.52f,
                createdOffsetMs = -8 * HOUR_MS,
                dueOffsetMs = 2 * HOUR_MS,
            ),
            mem(
                id = "seed_04",
                type = MemoryType.EVENT,
                title = "Dinner with Maya & Arjun",
                content = "8:00 PM reservation under Maya's name. Try the handmade tagliatelle.",
                categoryId = CAT_EVENTS_TASKS,
                importance = 0.78f,
                createdOffsetMs = -1 * DAY_MS,
                dueOffsetMs = 1 * DAY_MS,
            ),
            mem(
                id = "seed_05",
                type = MemoryType.TASK,
                title = "Send signed lease addendum",
                content = "Emailed PDF copy to landlord and archived confirmation receipt.",
                categoryId = CAT_EVENTS_TASKS,
                importance = 0.65f,
                createdOffsetMs = -5 * DAY_MS,
                dueOffsetMs = -2 * DAY_MS,
                completedOffsetMs = -2 * DAY_MS + HOUR_MS,
            ),
            mem(
                id = "seed_06",
                type = MemoryType.EVENT,
                title = "Quarterly eye exam",
                content = "Prescription unchanged; slight anti-glare coating recommended for night driving.",
                categoryId = CAT_EVENTS_TASKS,
                importance = 0.60f,
                createdOffsetMs = -9 * DAY_MS,
                dueOffsetMs = -4 * DAY_MS,
                completedOffsetMs = -4 * DAY_MS + 2 * HOUR_MS,
            ),

            // Ideas & thoughts
            mem(
                id = "seed_07",
                type = MemoryType.TEXT,
                title = "Calm software Manifesto",
                content = "Tools that respect attention shouldn't shout with badges or neon gradients. Quiet typography and predictable gestures feel like paper.",
                categoryId = CAT_IDEAS_THOUGHTS,
                importance = 0.90f,
                createdOffsetMs = -6 * HOUR_MS,
            ),
            mem(
                id = "seed_08",
                type = MemoryType.TEXT,
                title = "Weekend photo essay: monsoon shadows",
                content = "Shoot monochrome architectural silhouettes right after rain using 35mm focal length.",
                categoryId = CAT_IDEAS_THOUGHTS,
                importance = 0.72f,
                createdOffsetMs = -2 * DAY_MS,
            ),
            mem(
                id = "seed_09",
                type = MemoryType.TEXT,
                title = "Book quote: The Poetics of Space",
                content = "A house that has been experienced is not an inert box. Inhabited space transcends geometrical space.",
                categoryId = CAT_IDEAS_THOUGHTS,
                importance = 0.81f,
                createdOffsetMs = -4 * DAY_MS,
            ),
            mem(
                id = "seed_10",
                type = MemoryType.TEXT,
                title = "Analog timer concept",
                content = "A weighted rotary dial on the desk that glows faintly white only when 5 minutes remain.",
                categoryId = CAT_IDEAS_THOUGHTS,
                importance = 0.44f,
                createdOffsetMs = -7 * DAY_MS,
            ),
            mem(
                id = "seed_11",
                type = MemoryType.TEXT,
                title = "Evening reflection on deep work",
                content = "Two uninterrupted 90-minute morning blocks beat six fragmented hours every single week.",
                categoryId = CAT_IDEAS_THOUGHTS,
                importance = 0.67f,
                createdOffsetMs = -10 * DAY_MS,
            ),

            // Work & study
            mem(
                id = "seed_12",
                type = MemoryType.TEXT,
                title = "Compose RenderEffect blur notes",
                content = "API 31+ supports RenderEffect.createBlurEffect; older devices need a crisp translucent fallback with top specular highlight.",
                categoryId = CAT_WORK_STUDY,
                importance = 0.95f,
                createdOffsetMs = -4 * HOUR_MS,
            ),
            mem(
                id = "seed_13",
                type = MemoryType.TASK,
                title = "Review architecture RFC for offline sync",
                content = "Check conflict resolution edge cases for deleted categories and reminder tombstones.",
                categoryId = CAT_WORK_STUDY,
                importance = 0.85f,
                createdOffsetMs = -1 * DAY_MS,
                dueOffsetMs = 6 * HOUR_MS,
            ),
            mem(
                id = "seed_14",
                type = MemoryType.TEXT,
                title = "SQLite WAL checkpoint tuning",
                content = "Keep Room transactions small and batch seed inserts inside withTransaction to avoid frame drops.",
                categoryId = CAT_WORK_STUDY,
                importance = 0.74f,
                createdOffsetMs = -3 * DAY_MS,
            ),
            mem(
                id = "seed_15",
                type = MemoryType.TASK,
                title = "Finish distributed systems lecture 7",
                content = "Completed Raft leader election notes and drew state machine diagram.",
                categoryId = CAT_WORK_STUDY,
                importance = 0.58f,
                createdOffsetMs = -6 * DAY_MS,
                dueOffsetMs = -3 * DAY_MS,
                completedOffsetMs = -3 * DAY_MS + 3 * HOUR_MS,
            ),
            mem(
                id = "seed_16",
                type = MemoryType.TEXT,
                title = "Perspective projection math reference",
                content = "Rotate around Y (yaw) then X (pitch), divide X and Y by (cameraZ - z), sort back-to-front by rotated Z.",
                categoryId = CAT_WORK_STUDY,
                importance = 0.79f,
                createdOffsetMs = -8 * DAY_MS,
            ),

            // Personal (family, friends, health)
            mem(
                id = "seed_17",
                type = MemoryType.TEXT,
                title = "Mom's birthday gift idea",
                content = "She mentioned wanting a linen reading shawl and a hardcover botanical sketchbook.",
                categoryId = CAT_PERSONAL,
                importance = 0.91f,
                createdOffsetMs = -1 * DAY_MS,
            ),
            mem(
                id = "seed_18",
                type = MemoryType.TEXT,
                title = "5K morning run pacing",
                content = "Felt steady at 5:15/km along the lake loop; keep cadence light and hydrate early.",
                categoryId = CAT_PERSONAL,
                importance = 0.63f,
                createdOffsetMs = -3 * DAY_MS,
            ),
            mem(
                id = "seed_19",
                type = MemoryType.EVENT,
                title = "Call Dad on Sunday evening",
                content = "Catch up on his garden renovation and plan next month's train tickets.",
                categoryId = CAT_PERSONAL,
                importance = 0.84f,
                createdOffsetMs = -2 * DAY_MS,
                dueOffsetMs = 2 * DAY_MS,
            ),
            mem(
                id = "seed_20",
                type = MemoryType.TASK,
                title = "Schedule annual blood panel",
                content = "Fasting morning slot booked and results saved in health folder.",
                categoryId = CAT_PERSONAL,
                importance = 0.70f,
                createdOffsetMs = -11 * DAY_MS,
                dueOffsetMs = -5 * DAY_MS,
                completedOffsetMs = -5 * DAY_MS + HOUR_MS,
            ),
        )
    }

    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 86_400_000L
}
