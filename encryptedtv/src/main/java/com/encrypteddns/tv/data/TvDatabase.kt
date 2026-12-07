package com.encrypteddns.tv.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.encrypteddns.tv.data.dao.CustomDnsRuleDao
import com.encrypteddns.tv.data.dao.DnsLogDao
import com.encrypteddns.tv.data.dao.FilterListDao
import com.encrypteddns.tv.data.dao.FirewallRuleDao
import com.encrypteddns.tv.data.dao.WhitelistDomainDao
import com.encrypteddns.tv.data.entities.CustomDnsRule
import com.encrypteddns.tv.data.entities.DnsLogEntry
import com.encrypteddns.tv.data.entities.FilterList
import com.encrypteddns.tv.data.entities.FirewallRule
import com.encrypteddns.tv.data.entities.WhitelistDomain

@Database(
    entities = [
        DnsLogEntry::class,
        FilterList::class,
        WhitelistDomain::class,
        CustomDnsRule::class,
        FirewallRule::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class TvDatabase : RoomDatabase() {

    abstract fun dnsLogDao(): DnsLogDao
    abstract fun filterListDao(): FilterListDao
    abstract fun whitelistDomainDao(): WhitelistDomainDao
    abstract fun customDnsRuleDao(): CustomDnsRuleDao
    abstract fun firewallRuleDao(): FirewallRuleDao

    companion object {
        @Volatile
        private var INSTANCE: TvDatabase? = null

        fun getInstance(context: Context): TvDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        @Suppress("DEPRECATION")
        private fun buildDatabase(context: Context): TvDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                TvDatabase::class.java,
                "encryptedtv_database",
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
