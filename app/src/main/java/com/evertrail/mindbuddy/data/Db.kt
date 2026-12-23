package com.evertrail.mindbuddy.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val nickname: String = "",
    val ageRange: String = "",
    val gender: String = "",
    val cbtFamiliarity: String = "",
    val routeId: String = "growth",
    val quizScore: Int = 0,
    val planStartEpochDay: Long = 0,
    val onboarded: Boolean = false,
)

@Entity(tableName = "mood")
data class MoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val createdAt: Long,
    val score: Int, // 1..5
    val tags: String = "", // comma-separated emotion tags
    val note: String = "",
    val energy: Int = 5, // 0..10
)

@Entity(tableName = "today_task")
data class TaskEntity(
    @PrimaryKey val id: String, // "$epochDay:$kind"
    val epochDay: Long,
    val kind: String,
    val title: String,
    val detail: String,
    val done: Boolean = false,
    val points: Int = 0,
)

@Entity(tableName = "worksheet")
data class WorksheetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val typeId: String,
    val title: String,
    val status: String, // draft | planned | completed
    val answers: String = "", // unit-separator joined, one per prompt
    val moodBefore: Int = 0,
    val moodAfter: Int = 0,
    val plannedEpochDay: Long = 0,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "behavioral")
data class BehavioralEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val activities: String = "",
    val responsibilities: String = "",
    val durationMinutes: Int = 15,
    val reminder: Boolean = false,
    val done: Boolean = false,
    val depressionBefore: Int = 5,
    val pleasureBefore: Int = 5,
    val achievementBefore: Int = 5,
    val depressionAfter: Int = -1,
    val pleasureAfter: Int = -1,
    val achievementAfter: Int = -1,
    val createdAt: Long,
)

@Entity(tableName = "chat")
data class ChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // user | mindy
    val text: String,
    val createdAt: Long,
)

@Entity(tableName = "points")
data class PointsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val amount: Int,
    val reason: String,
)

@Entity(tableName = "daily")
data class DailyEntity(@PrimaryKey val epochDay: Long)

@Entity(tableName = "challenge")
data class ChallengeEntity(
    @PrimaryKey val id: String,
    val joinedEpochDay: Long,
    val checkinDays: String = "", // comma-separated epoch days
    val completed: Boolean = false,
)

@Entity(tableName = "course_progress")
data class CourseProgressEntity(
    @PrimaryKey val lessonId: String,
    val completedAt: Long = 0,
    val quizScore: Int = -1,
    val quizAttemptAt: Long = 0,
)

@Entity(tableName = "community_post")
data class CommunityPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val liked: Boolean = false,
    val saved: Boolean = false,
)

@Entity(tableName = "community_reply")
data class CommunityReplyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: Long,
    val body: String,
    val createdAt: Long,
)

@Dao
interface MindBuddyDao {
    @Query("SELECT * FROM profile WHERE id = 1") suspend fun profile(): ProfileEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveProfile(p: ProfileEntity)

    @Query("SELECT * FROM mood ORDER BY createdAt DESC") suspend fun moods(): List<MoodEntity>
    @Insert suspend fun insertMood(m: MoodEntity): Long
    @Query("DELETE FROM mood WHERE id = :id") suspend fun deleteMood(id: Long)

    @Query("SELECT * FROM today_task WHERE epochDay = :day ORDER BY kind") suspend fun tasks(day: Long): List<TaskEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertTasks(t: List<TaskEntity>)
    @Update suspend fun updateTask(t: TaskEntity)

    @Query("SELECT * FROM worksheet ORDER BY updatedAt DESC") suspend fun worksheets(): List<WorksheetEntity>
    @Insert suspend fun insertWorksheet(w: WorksheetEntity): Long
    @Update suspend fun updateWorksheet(w: WorksheetEntity)
    @Query("DELETE FROM worksheet WHERE id = :id") suspend fun deleteWorksheet(id: Long)

    @Query("SELECT * FROM behavioral ORDER BY createdAt DESC") suspend fun behaviorals(): List<BehavioralEntity>
    @Insert suspend fun insertBehavioral(b: BehavioralEntity): Long
    @Update suspend fun updateBehavioral(b: BehavioralEntity)

    @Query("SELECT * FROM chat ORDER BY createdAt ASC") suspend fun chats(): List<ChatEntity>
    @Insert suspend fun insertChat(c: ChatEntity)
    @Query("DELETE FROM chat") suspend fun clearChats()

    @Query("SELECT * FROM points ORDER BY id DESC") suspend fun points(): List<PointsEntity>
    @Insert suspend fun insertPoints(p: PointsEntity)

    @Query("SELECT epochDay FROM daily") suspend fun activeDays(): List<Long>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun markActive(d: DailyEntity)

    @Query("SELECT * FROM challenge") suspend fun challenges(): List<ChallengeEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveChallenge(c: ChallengeEntity)
    @Query("DELETE FROM challenge WHERE id = :id") suspend fun deleteChallenge(id: String)

    @Query("SELECT * FROM course_progress") suspend fun courseProgress(): List<CourseProgressEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveCourseProgress(c: CourseProgressEntity)

    @Query("SELECT * FROM community_post ORDER BY createdAt DESC") suspend fun posts(): List<CommunityPostEntity>
    @Insert suspend fun insertPost(p: CommunityPostEntity): Long
    @Update suspend fun updatePost(p: CommunityPostEntity)
    @Query("DELETE FROM community_post WHERE id = :id") suspend fun deletePost(id: Long)
    @Query("SELECT * FROM community_reply ORDER BY createdAt ASC") suspend fun replies(): List<CommunityReplyEntity>
    @Insert suspend fun insertReply(r: CommunityReplyEntity)
    @Query("DELETE FROM community_reply WHERE postId = :postId") suspend fun deleteReplies(postId: Long)

    @Query("DELETE FROM mood") suspend fun wipeMoods()
    @Query("DELETE FROM today_task") suspend fun wipeTasks()
    @Query("DELETE FROM worksheet") suspend fun wipeWorksheets()
    @Query("DELETE FROM behavioral") suspend fun wipeBehaviorals()
    @Query("DELETE FROM points") suspend fun wipePoints()
    @Query("DELETE FROM daily") suspend fun wipeDaily()
    @Query("DELETE FROM challenge") suspend fun wipeChallenges()
    @Query("DELETE FROM course_progress") suspend fun wipeCourses()
    @Query("DELETE FROM community_post") suspend fun wipePosts()
    @Query("DELETE FROM community_reply") suspend fun wipeReplies()
    @Query("DELETE FROM profile") suspend fun wipeProfile()
}

@Database(
    entities = [
        ProfileEntity::class, MoodEntity::class, TaskEntity::class, WorksheetEntity::class,
        BehavioralEntity::class, ChatEntity::class, PointsEntity::class, DailyEntity::class,
        ChallengeEntity::class, CourseProgressEntity::class, CommunityPostEntity::class,
        CommunityReplyEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MindBuddyDb : RoomDatabase() {
    abstract fun dao(): MindBuddyDao

    companion object {
        @Volatile private var instance: MindBuddyDb? = null
        fun get(context: Context): MindBuddyDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, MindBuddyDb::class.java, "mindbuddy.db")
                .fallbackToDestructiveMigration()
                .build().also { instance = it }
        }
    }
}
