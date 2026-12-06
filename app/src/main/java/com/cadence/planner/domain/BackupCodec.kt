package com.cadence.planner.domain

/**
 * Zero-dependency, versioned JSON backup serializer and validating parser.
 * Format version 1 is human-readable and safe to export/import across devices and reinstalls.
 */
object BackupCodec {

    const val CURRENT_SCHEMA_VERSION = 1

    fun encode(payload: BackupPayload): String {
        val sb = StringBuilder(2048)
        sb.append("{\n")
        sb.append("  \"schemaVersion\": ").append(payload.schemaVersion).append(",\n")
        sb.append("  \"exportedAtMillis\": ").append(payload.exportedAtMillis).append(",\n")
        sb.append("  \"appVersion\": ").append(jsonString(payload.appVersion)).append(",\n")

        sb.append("  \"courses\": [")
        payload.courses.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {")
            sb.append("\"id\":").append(c.id).append(',')
            sb.append("\"title\":").append(jsonString(c.title)).append(',')
            sb.append("\"code\":").append(jsonString(c.code)).append(',')
            sb.append("\"instructor\":").append(jsonString(c.instructor)).append(',')
            sb.append("\"colorArgb\":").append(c.colorArgb).append(',')
            sb.append("\"creditHours\":").append(c.creditHours?.toString() ?: "null").append(',')
            sb.append("\"notes\":").append(jsonString(c.notes)).append(',')
            sb.append("\"isArchived\":").append(c.isArchived).append(',')
            sb.append("\"createdAt\":").append(c.createdAt)
            sb.append('}')
        }
        sb.append(if (payload.courses.isEmpty()) "],\n" else "\n  ],\n")

        sb.append("  \"classSessions\": [")
        payload.classSessions.forEachIndexed { idx, s ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {")
            sb.append("\"id\":").append(s.id).append(',')
            sb.append("\"courseId\":").append(s.courseId).append(',')
            sb.append("\"dayOfWeek\":").append(s.dayOfWeek).append(',')
            sb.append("\"startMinute\":").append(s.startMinute).append(',')
            sb.append("\"endMinute\":").append(s.endMinute).append(',')
            sb.append("\"room\":").append(jsonString(s.room)).append(',')
            sb.append("\"notes\":").append(jsonString(s.notes))
            sb.append('}')
        }
        sb.append(if (payload.classSessions.isEmpty()) "],\n" else "\n  ],\n")

        sb.append("  \"tasks\": [")
        payload.tasks.forEachIndexed { idx, t ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {")
            sb.append("\"id\":").append(t.id).append(',')
            sb.append("\"courseId\":").append(t.courseId?.toString() ?: "null").append(',')
            sb.append("\"title\":").append(jsonString(t.title)).append(',')
            sb.append("\"description\":").append(jsonString(t.description)).append(',')
            sb.append("\"activityType\":").append(jsonString(t.activityType.name)).append(',')
            sb.append("\"dueEpochMillis\":").append(t.dueEpochMillis).append(',')
            sb.append("\"priority\":").append(jsonString(t.priority.name)).append(',')
            sb.append("\"isCompleted\":").append(t.isCompleted).append(',')
            sb.append("\"completedAt\":").append(t.completedAt?.toString() ?: "null").append(',')
            sb.append("\"referenceLink\":").append(jsonString(t.referenceLink)).append(',')
            sb.append("\"personalNotes\":").append(jsonString(t.personalNotes)).append(',')
            sb.append("\"createdAt\":").append(t.createdAt).append(',')
            sb.append("\"reminders\":[")
            t.reminders.forEachIndexed { rIdx, r ->
                if (rIdx > 0) sb.append(',')
                sb.append('{')
                sb.append("\"offsetMinutes\":").append(r.offsetMinutes).append(',')
                sb.append("\"customTriggerMillis\":").append(r.customTriggerMillis?.toString() ?: "null").append(',')
                sb.append("\"isFired\":").append(r.isFired)
                sb.append('}')
            }
            sb.append("]}")
        }
        sb.append(if (payload.tasks.isEmpty()) "]\n" else "\n  ]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun decode(raw: String): Result<BackupPayload> = runCatching {
        val root = JsonParser(raw).parseValue() as? Map<*, *>
            ?: error("Backup file is not a valid JSON object.")

        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt()
            ?: error("Missing schemaVersion in backup file.")
        if (schemaVersion < 1 || schemaVersion > CURRENT_SCHEMA_VERSION) {
            error("Unsupported backup schema version: $schemaVersion.")
        }

        val exportedAt = (root["exportedAtMillis"] as? Number)?.toLong() ?: 0L
        val appVersion = root["appVersion"] as? String ?: "unknown"

        val coursesRaw = root["courses"] as? List<*> ?: error("Missing courses array.")
        val courses = coursesRaw.mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            val title = (obj["title"] as? String)?.trim().orEmpty()
            val code = (obj["code"] as? String)?.trim().orEmpty()
            if (title.isEmpty() && code.isEmpty()) return@mapNotNull null
            Course(
                id = (obj["id"] as? Number)?.toLong() ?: 0L,
                title = title.ifEmpty { code },
                code = code.ifEmpty { title.take(8).uppercase() },
                instructor = obj["instructor"] as? String ?: "",
                colorArgb = (obj["colorArgb"] as? Number)?.toLong() ?: 0xFF006A65L,
                creditHours = (obj["creditHours"] as? Number)?.toDouble(),
                notes = obj["notes"] as? String ?: "",
                isArchived = obj["isArchived"] as? Boolean ?: false,
                createdAt = (obj["createdAt"] as? Number)?.toLong() ?: 0L,
            )
        }

        val sessionsRaw = root["classSessions"] as? List<*> ?: emptyList<Any?>()
        val sessions = sessionsRaw.mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            val day = (obj["dayOfWeek"] as? Number)?.toInt() ?: return@mapNotNull null
            val start = (obj["startMinute"] as? Number)?.toInt() ?: return@mapNotNull null
            val end = (obj["endMinute"] as? Number)?.toInt() ?: return@mapNotNull null
            if (day !in 1..7 || start < 0 || end <= start || end > 1440) return@mapNotNull null
            ClassSession(
                id = (obj["id"] as? Number)?.toLong() ?: 0L,
                courseId = (obj["courseId"] as? Number)?.toLong() ?: return@mapNotNull null,
                dayOfWeek = day,
                startMinute = start,
                endMinute = end,
                room = obj["room"] as? String ?: "",
                notes = obj["notes"] as? String ?: "",
            )
        }

        val tasksRaw = root["tasks"] as? List<*> ?: error("Missing tasks array.")
        val tasks = tasksRaw.mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            val title = (obj["title"] as? String)?.trim().orEmpty()
            val due = (obj["dueEpochMillis"] as? Number)?.toLong() ?: return@mapNotNull null
            if (title.isEmpty()) return@mapNotNull null
            val remindersList = (obj["reminders"] as? List<*>).orEmpty().mapNotNull { rItem ->
                val rObj = rItem as? Map<*, *> ?: return@mapNotNull null
                TaskReminder(
                    offsetMinutes = (rObj["offsetMinutes"] as? Number)?.toLong() ?: 60L,
                    customTriggerMillis = (rObj["customTriggerMillis"] as? Number)?.toLong(),
                    isFired = rObj["isFired"] as? Boolean ?: false,
                )
            }
            AcademicTask(
                id = (obj["id"] as? Number)?.toLong() ?: 0L,
                courseId = (obj["courseId"] as? Number)?.toLong(),
                title = title,
                description = obj["description"] as? String ?: "",
                activityType = ActivityType.fromName(obj["activityType"] as? String),
                dueEpochMillis = due,
                priority = Priority.fromName(obj["priority"] as? String),
                isCompleted = obj["isCompleted"] as? Boolean ?: false,
                completedAt = (obj["completedAt"] as? Number)?.toLong(),
                referenceLink = obj["referenceLink"] as? String ?: "",
                personalNotes = obj["personalNotes"] as? String ?: "",
                createdAt = (obj["createdAt"] as? Number)?.toLong() ?: 0L,
                reminders = remindersList,
            )
        }

        BackupPayload(
            schemaVersion = schemaVersion,
            exportedAtMillis = exportedAt,
            appVersion = appVersion,
            courses = courses,
            classSessions = sessions,
            tasks = tasks,
        )
    }

    private fun jsonString(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class JsonParser(private val input: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) error("Unexpected end of JSON.")
            return when (val ch = input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected character '$ch' at index $pos.")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> error("Expected ',' or '}' at index $pos.")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list += parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> error("Expected ',' or ']' at index $pos.")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\') {
                    if (pos >= input.length) error("Unterminated escape sequence.")
                    when (val esc = input[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > input.length) error("Invalid unicode escape.")
                            val hex = input.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> error("Invalid escape '\\$esc'.")
                    }
                } else {
                    sb.append(ch)
                }
            }
            error("Unterminated string.")
        }

        private fun parseBoolean(): Boolean {
            return if (input.startsWith("true", pos)) {
                pos += 4
                true
            } else if (input.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                error("Invalid boolean at index $pos.")
            }
        }

        private fun parseNull(): Any? {
            if (input.startsWith("null", pos)) {
                pos += 4
                return null
            }
            error("Invalid null at index $pos.")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isFloat = false
            if (peek() == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (peek() == 'e' || peek() == 'E') {
                isFloat = true
                pos++
                if (peek() == '+' || peek() == '-') pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peek(): Char = if (pos < input.length) input[pos] else '\u0000'

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                error("Expected '$expected' at index $pos.")
            }
            pos++
        }
    }
}
