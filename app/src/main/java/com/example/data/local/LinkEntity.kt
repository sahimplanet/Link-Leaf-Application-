package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.LinkDateTime
import com.example.data.LinkDto
import com.example.data.LinkItem
import com.example.data.UrlHelper

@Entity(tableName = "links")
data class LinkEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val timestampEpochMillis: Long,
    val summary: String? = null,
    val tagsCsv: String = "",
    val viaUrl: String? = null,
) {
    fun toDomain(): LinkItem = LinkItem(
        id = id,
        title = title,
        url = url,
        timestampEpochMillis = timestampEpochMillis,
        summary = summary?.takeIf { it.isNotBlank() },
        tags = UrlHelper.parseTagsCsv(tagsCsv),
        viaUrl = viaUrl?.takeIf { it.isNotBlank() },
    )

    companion object {
        fun fromDomain(item: LinkItem): LinkEntity = LinkEntity(
            id = item.id,
            title = item.title.trim(),
            url = item.url.trim(),
            timestampEpochMillis = item.timestampEpochMillis,
            summary = item.summary?.trim()?.takeIf { it.isNotBlank() },
            tagsCsv = item.tags.joinToString(", "),
            viaUrl = item.viaUrl?.trim()?.takeIf { it.isNotBlank() },
        )

        fun fromDto(dto: LinkDto): LinkEntity {
            val epoch = dto.datetime?.toEpochMillis()
                ?: LinkDateTime.parseIsoDate(dto.date)?.toEpochMillis()
                ?: System.currentTimeMillis()
            return LinkEntity(
                id = dto.id?.takeIf { it.isNotBlank() } ?: UrlHelper.generateId(),
                title = dto.title.trim(),
                url = dto.url.trim(),
                timestampEpochMillis = epoch,
                summary = dto.summary?.trim()?.takeIf { it.isNotBlank() },
                tagsCsv = dto.tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().joinToString(", "),
                viaUrl = dto.via?.trim()?.takeIf { it.isNotBlank() },
            )
        }
    }
}
