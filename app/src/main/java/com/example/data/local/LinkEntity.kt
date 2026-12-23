package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.IsoDateHelper
import com.example.data.LinkDto
import com.example.data.LinkItem
import com.example.data.LinkRowDto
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
    val userId: String? = null,
    val icon: String = "link",
    val isActive: Boolean = true,
    val position: Int = 0,
    val clickCount: Int = 0,
) {
    fun toDomain(): LinkItem = LinkItem(
        id = id,
        title = title,
        url = url,
        timestampEpochMillis = timestampEpochMillis,
        summary = summary?.takeIf { it.isNotBlank() },
        tags = UrlHelper.parseTagsCsv(tagsCsv),
        viaUrl = viaUrl?.takeIf { it.isNotBlank() },
        userId = userId,
        icon = icon,
        isActive = isActive,
        position = position,
        clickCount = clickCount,
    )

    companion object {
        fun fromDomain(item: LinkItem): LinkEntity = LinkEntity(
            id = item.id,
            title = item.title.trim().take(80),
            url = item.url.trim(),
            timestampEpochMillis = item.timestampEpochMillis,
            summary = item.summary?.trim()?.takeIf { it.isNotBlank() }?.take(120),
            tagsCsv = item.tags.joinToString(", "),
            viaUrl = item.viaUrl?.trim()?.takeIf { it.isNotBlank() },
            userId = item.userId,
            icon = item.icon.ifBlank { "link" }.take(32),
            isActive = item.isActive,
            position = item.position,
            clickCount = item.clickCount.coerceAtLeast(0),
        )

        fun fromDto(dto: LinkDto): LinkEntity {
            val epoch = IsoDateHelper.parseUtcOrFallback(dto.createdAt ?: dto.updatedAt ?: dto.date)
            val resolvedDesc = (dto.description ?: dto.summary)?.trim()?.takeIf { it.isNotBlank() }
            return LinkEntity(
                id = dto.id?.takeIf { it.isNotBlank() } ?: UrlHelper.generateId(),
                title = dto.title.trim().take(80),
                url = dto.url.trim(),
                timestampEpochMillis = epoch,
                summary = resolvedDesc?.take(120),
                tagsCsv = dto.tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().joinToString(", "),
                viaUrl = dto.via?.trim()?.takeIf { it.isNotBlank() },
                userId = dto.userId,
                icon = dto.icon.ifBlank { "link" }.take(32),
                isActive = dto.isActive,
                position = dto.position,
                clickCount = dto.clickCount.coerceAtLeast(0),
            )
        }

        fun fromSupabaseRow(row: LinkRowDto, existing: LinkEntity? = null): LinkEntity {
            val epoch = IsoDateHelper.parseUtcOrFallback(row.createdAt ?: row.updatedAt)
            return LinkEntity(
                id = row.id,
                title = row.title.trim().take(80),
                url = row.url.trim(),
                timestampEpochMillis = epoch,
                summary = row.description.trim().takeIf { it.isNotBlank() }?.take(120),
                tagsCsv = existing?.tagsCsv.orEmpty(),
                viaUrl = existing?.viaUrl,
                userId = row.userId,
                icon = row.icon.ifBlank { "link" }.take(32),
                isActive = row.isActive,
                position = row.position,
                clickCount = row.clickCount.coerceAtLeast(0),
            )
        }
    }
}
