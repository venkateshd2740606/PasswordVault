package com.passwordvault.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.passwordvault.data.local.database.dao.*
import com.passwordvault.data.local.database.entity.*

@Database(
    entities = [
        UserEntity::class, OtpChallengeEntity::class, FriendEntity::class,
        GroupEntity::class, GroupMemberEntity::class, CategoryEntity::class,
        ExpenseEntity::class, SettlementEntity::class, ActivityEntity::class,
        InviteLinkEntity::class, StreakEntity::class, AchievementEntity::class,
        PersonalExpenseEntity::class,
        VaultEntryEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class PasswordVaultDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun otpDao(): OtpDao
    abstract fun friendDao(): FriendDao
    abstract fun groupDao(): GroupDao
    abstract fun groupMemberDao(): GroupMemberDao
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun settlementDao(): SettlementDao
    abstract fun activityDao(): ActivityDao
    abstract fun inviteDao(): InviteDao
    abstract fun streakDao(): StreakDao
    abstract fun achievementDao(): AchievementDao
    abstract fun personalExpenseDao(): PersonalExpenseDao
    abstract fun vaultEntryDao(): VaultEntryDao
}
