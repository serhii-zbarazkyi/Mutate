package com.serhiizbarazkyi.mutate

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromTriggerType(value: TriggerType?): Int {
        return value?.code ?: TriggerType.ANY_CHANGE.code
    }

    @TypeConverter
    fun toTriggerType(value: Int?): TriggerType {
        return value?.let { TriggerType.fromCode(it) } ?: TriggerType.ANY_CHANGE
    }
}