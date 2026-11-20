package com.cs407.studytrace.Helpers.ical

import com.cs407.studytrace.data.local.CalenderData.CalendarEventEntity
import com.cs407.studytrace.data.local.CalenderData.CalendarItemType

object CanvasEventMapper{

    //CITE: used claude to generate the REGEX
    private val CouserSuffix = Regex("""\s*\[([^\[\]]+)]\s*$""")
    private val ContextId = Regex("""include_contexts=(course_\d+)""")
    private val ExamWords  = Regex("""\b(exam|midterm|quiz)\b""", RegexOption.IGNORE_CASE)

    // Turns a parsed iCal event into a Room row: splits off the [COURSE] tag and guesses ASSIGNMENT/EXAM/EVENT.
    fun toEntity(event : IcsEvent, userId: String, fetchedAt:Long): CalendarEventEntity{
        val suffix = CouserSuffix.find(event.summary)
        val title =(if(suffix != null) event.summary.removeRange(suffix.range) else event.summary).trim()
        return CalendarEventEntity(
            userId = userId,
            uid = event.uid,
            type = when {
                ExamWords.containsMatchIn(title) -> CalendarItemType.EXAM
                event.uid.startsWith("event-assignment") -> CalendarItemType.ASSIGNMENT
                else -> CalendarItemType.EVENT
            },
            title = title,
            courseLabel = suffix?.groupValues?.get(1).orEmpty(),
            canvasContextId = ContextId.find(event.url)?.groupValues?.get(1).orEmpty(),
            startMillis = event.startMillis,
            endMillis = event.endMillis,
            allDay = event.allDay,
            location = event.location,
            description = event.description.take(2_000),
            url = event.url,
            fetchedAtMillis = fetchedAt,
        )
    }
}