package ru.izidz.app.data.local

import androidx.room.Embedded
import androidx.room.Relation

 data class DailyWithSubject(
    @Embedded val lesson: DailyScheduleEntity,
    @Relation(parentColumn = "subjectId", entityColumn = "id")
    val subject: SubjectEntity?
)

data class BaseWithSubject(
    @Embedded val lesson: BaseScheduleEntity,
    @Relation(parentColumn = "subjectId", entityColumn = "id")
    val subject: SubjectEntity?
)
