package com.invisibleline.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.invisibleline.app.domain.model.CapsuleContentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

class Converters {
    @TypeConverter
    fun fromCapsuleType(value: CapsuleContentType): String = value.name

    @TypeConverter
    fun toCapsuleType(value: String): CapsuleContentType = CapsuleContentType.valueOf(value)
}

@Database(
    entities = [CapsuleItemEntity::class, GoldenCardEntity::class, CustomMoodEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun capsuleDao(): CapsuleDao
    abstract fun goldenCardDao(): GoldenCardDao
    abstract fun customMoodDao(): CustomMoodDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "invisible_line.db"
                ).build()
                INSTANCE = instance
                seedDefaultGoldenCards(instance)
                instance
            }
        }

        private fun seedDefaultGoldenCards(db: AppDatabase) {
            CoroutineScope(Dispatchers.IO).launch {
                if (db.goldenCardDao().count() == 0) {
                    db.goldenCardDao().insertAll(
                        listOf(
                            GoldenCardEntity(
                                id = UUID.randomUUID().toString(),
                                title = "معافیت از ظرف شستن",
                                description = "امشب نوبت شستن ظرف‌ها با من نیست!",
                                remainingQuota = 2,
                                maxQuota = 2,
                                resetPeriod = "WEEKLY"
                            ),
                            GoldenCardEntity(
                                id = UUID.randomUUID().toString(),
                                title = "حق با توئه!",
                                description = "پایان فوری بحث بدون هیچ توضیح اضافه‌ای",
                                remainingQuota = 1,
                                maxQuota = 1,
                                resetPeriod = "WEEKLY"
                            ),
                            GoldenCardEntity(
                                id = UUID.randomUUID().toString(),
                                title = "انتخاب فیلم و شام امشب",
                                description = "حق وتوی کامل برای انتخاب شام و فیلم امشب",
                                remainingQuota = 2,
                                maxQuota = 2,
                                resetPeriod = "MONTHLY"
                            )
                        )
                    )
                }
            }
        }
    }
}
