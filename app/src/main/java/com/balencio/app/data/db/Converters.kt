package com.balencio.app.data.db

import androidx.room.TypeConverter
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.DispatchedByType

class Converters {
    @TypeConverter fun fromOrderStatus(value: OrderStatus): String = value.name
    @TypeConverter fun toOrderStatus(value: String): OrderStatus = OrderStatus.valueOf(value)
    @TypeConverter fun fromDispatchedByType(value: DispatchedByType): String = value.name
    @TypeConverter fun toDispatchedByType(value: String): DispatchedByType = DispatchedByType.valueOf(value)
}
