package com.p4mindset.tutorials

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Small key/value table. Holds the selected academic year so SQL queries can filter by it. */
@Entity(tableName = "app_settings")
data class AppSetting(
    @PrimaryKey val settingKey: String,
    val settingValue: String
)
