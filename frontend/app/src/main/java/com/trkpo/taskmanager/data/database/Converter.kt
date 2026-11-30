package com.trkpo.taskmanager.data.database

import androidx.room3.ColumnTypeConverter
import com.trkpo.taskmanager.data.database.model.Member
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json

object Converter {
    @ColumnTypeConverter
    fun fromMembers(members: List<Member>?): String? = members?.let { Json.encodeToString(it) }

    @ColumnTypeConverter
    fun toMembers(str: String?): List<Member>? = str?.let { Json.decodeFromString(it) }

    @ColumnTypeConverter
    fun fromMember(member: Member): String = member.name

    @ColumnTypeConverter
    fun toMember(str: String): Member = Member(str)

    @ColumnTypeConverter
    fun fromLocalDate(date: LocalDate): String = date.toString()

    @ColumnTypeConverter
    fun toLocalDate(str: String): LocalDate = LocalDate.parse(str)
}
