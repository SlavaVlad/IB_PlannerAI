package com.npu.ibojevplanner

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import com.npu.ibojevplanner.domain.EventDraft
import com.npu.ibojevplanner.domain.EventValidator
import java.time.ZoneId

data class WritableCalendar(val id: Long, val label: String)

class CalendarStore(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    fun calendars(): List<WritableCalendar> = buildList {
        resolver.query(Calendars.CONTENT_URI,
            arrayOf(Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME),
            "${Calendars.CALENDAR_ACCESS_LEVEL} >= ? AND ${Calendars.VISIBLE} = 1",
            arrayOf(Calendars.CAL_ACCESS_CONTRIBUTOR.toString()), null)?.use { cursor ->
            while (cursor.moveToNext()) add(WritableCalendar(cursor.getLong(0), "${cursor.getString(1)} • ${cursor.getString(2)}"))
        } ?: error("Не удалось получить календари.")
    }

    fun save(draft: EventDraft, calendarId: Long, zone: ZoneId): String {
        require(EventValidator.errors(draft, zone).isEmpty()) { "Проверьте обязательные поля карточки." }
        check(calendars().any { it.id == calendarId }) { "Выбранный календарь больше недоступен для записи." }
        val (begin, end) = EventValidator.interval(draft, zone)
        val timezone = if (draft.allDay) "UTC" else zone.id
        val values = ContentValues().apply {
            put(Events.CALENDAR_ID, calendarId)
            put(Events.TITLE, draft.title.trim())
            put(Events.DESCRIPTION, draft.description.trim())
            put(Events.DTSTART, begin)
            put(Events.DTEND, end)
            put(Events.EVENT_TIMEZONE, timezone)
            put(Events.ALL_DAY, if (draft.allDay) 1 else 0)
            put(Events.HAS_ALARM, 0)
        }
        val uri = resolver.insert(Events.CONTENT_URI, values)
            ?: error("Календарь не вернул результат записи. Проверьте его перед повторной попыткой.")
        val verified = resolver.query(uri,
            arrayOf(Events.CALENDAR_ID, Events.TITLE, Events.DESCRIPTION, Events.DTSTART, Events.DTEND, Events.ALL_DAY),
            null, null, null)?.use { cursor ->
            cursor.moveToFirst() && cursor.getLong(0) == calendarId && cursor.getString(1) == draft.title.trim() &&
                cursor.getString(2).orEmpty() == draft.description.trim() && cursor.getLong(3) == begin &&
                cursor.getLong(4) == end && cursor.getInt(5) == (if (draft.allDay) 1 else 0)
        } ?: false
        check(verified) { "Запись отправлена (ID ${ContentUris.parseId(uri)}), но её поля не подтверждены. Проверьте календарь, не повторяйте сохранение." }
        return "Событие создано."
    }
}
