package com.example.easylife.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.util.BalanceBucket
import com.example.easylife.data.util.BalanceProfilePreferences
import com.example.easylife.data.util.Balanceprofile
import com.example.easylife.data.util.BalanceprofileConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BalanceProfileChangeResult(
    val activeProfile: Balanceprofile?,
    val unassignedReasons: List<String>,
    val removedStaleReasons: List<String>,
    val needsProfileCreation: Boolean
)

class BalanceProfileRepository(
    private val database: EasyLifeDatabase,
    private val preferences: BalanceProfilePreferences
) {
    constructor(context: Context, database: EasyLifeDatabase = EasyLifeDatabase.getDatabase(context)) :
        this(database, BalanceProfilePreferences(context))

    private val helperBalanceDao = database.helperBalanceDao()
    private val zweckDao = database.zweckDao()

    fun getSelectedProfileId(): Int = preferences.getSelectedBalanceProfileId()

    fun setSelectedProfileId(profileId: Int) {
        preferences.setSelectedBalanceProfileId(profileId)
    }

    suspend fun getAllProfiles(): List<Balanceprofile> = withContext(Dispatchers.IO) {
        helperBalanceDao.getAll().map { BalanceprofileConverter.deserialize(it) }
    }

    suspend fun getProfileById(id: Int): Balanceprofile? = withContext(Dispatchers.IO) {
        helperBalanceDao.getById(id)?.let { BalanceprofileConverter.deserialize(it) }
    }

    /**
     * Port von Check_for_existing_Balanceprofile() (Balance_PageModel.cs):
     * Liest Key "Blanceprofile" aus SharedPreferences. Falls ungültig, wird das erste Profil aus der DB
     * geladen und in "Blanceprofile" gespeichert. Liefert null, wenn kein Profil existiert.
     */
    suspend fun ensureActiveProfile(): Balanceprofile? = withContext(Dispatchers.IO) {
        val savedId = preferences.getSelectedBalanceProfileId()
        if (savedId > 0) {
            val found = helperBalanceDao.getById(savedId)
            if (found != null) {
                return@withContext BalanceprofileConverter.deserialize(found)
            }
        }

        val all = helperBalanceDao.getAll()
        val first = all.firstOrNull() ?: return@withContext null
        val deserialized = BalanceprofileConverter.deserialize(first)
        preferences.setSelectedBalanceProfileId(deserialized.id)
        deserialized
    }

    /**
     * Port von Check_for_Changes() (Balance_PageModel.cs):
     * Prüft das aktive Profil gegen alle aktiven Zwecke, bereinigt gelöschte Zwecke aus allen 7 Eimern
     * und meldet nicht zugeordnete Zwecke.
     */
    suspend fun checkForChanges(profileId: Int? = null): BalanceProfileChangeResult = withContext(Dispatchers.IO) {
        val profile = if (profileId != null && profileId > 0) {
            getProfileById(profileId)
        } else {
            ensureActiveProfile()
        }

        if (profile == null) {
            val activeReasons = zweckDao.getActiveZwecke().mapNotNull { it.benutzerdefinierterZweck }
            return@withContext BalanceProfileChangeResult(
                activeProfile = null,
                unassignedReasons = activeReasons,
                removedStaleReasons = emptyList(),
                needsProfileCreation = true
            )
        }

        val activeReasons = zweckDao.getActiveZwecke().mapNotNull { it.benutzerdefinierterZweck }
        val eval = BalanceprofileConverter.checkForChanges(profile, activeReasons)

        if (eval.wasModified) {
            helperBalanceDao.update(BalanceprofileConverter.serialize(eval.cleanedProfile))
        }

        BalanceProfileChangeResult(
            activeProfile = eval.cleanedProfile,
            unassignedReasons = eval.unassignedReasons,
            removedStaleReasons = eval.removedStaleReasons,
            needsProfileCreation = false
        )
    }

    suspend fun createProfile(
        assignments: Map<String, BalanceBucket>,
        selectAfterCreate: Boolean = true
    ): Balanceprofile = withContext(Dispatchers.IO) {
        var profile = Balanceprofile(id = 0)
        for ((reason, bucket) in assignments) {
            profile = profile.withReasonInBucket(reason, bucket)
        }
        val entity = BalanceprofileConverter.serialize(profile)
        val newId = helperBalanceDao.insert(entity).toInt()
        val saved = profile.copy(id = newId)

        val totalProfiles = helperBalanceDao.getCount()
        if (selectAfterCreate || totalProfiles == 1) {
            preferences.setSelectedBalanceProfileId(newId)
        }
        saved
    }

    suspend fun updateProfile(profile: Balanceprofile) = withContext(Dispatchers.IO) {
        helperBalanceDao.update(BalanceprofileConverter.serialize(profile))
    }

    suspend fun assignReasonToBucket(
        profileId: Int,
        fullReason: String,
        bucket: BalanceBucket
    ): Balanceprofile? = withContext(Dispatchers.IO) {
        val existing = getProfileById(profileId) ?: return@withContext null
        val updated = existing.withReasonInBucket(fullReason, bucket)
        helperBalanceDao.update(BalanceprofileConverter.serialize(updated))
        updated
    }

    suspend fun assignReasons(
        profileId: Int,
        assignments: Map<String, BalanceBucket>
    ): Balanceprofile? = withContext(Dispatchers.IO) {
        var current = getProfileById(profileId) ?: return@withContext null
        for ((reason, bucket) in assignments) {
            current = current.withReasonInBucket(reason, bucket)
        }
        helperBalanceDao.update(BalanceprofileConverter.serialize(current))
        current
    }

    suspend fun deleteProfile(profileId: Int): Boolean = withContext(Dispatchers.IO) {
        database.withTransaction {
            val existing = helperBalanceDao.getById(profileId) ?: return@withTransaction false
            helperBalanceDao.deleteById(existing.id)

            if (preferences.getSelectedBalanceProfileId() == profileId) {
                val next = helperBalanceDao.getAll().firstOrNull()
                preferences.setSelectedBalanceProfileId(next?.id ?: 0)
            }
            true
        }
    }

    suspend fun removeReasonFromAllProfiles(fullReason: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val all = helperBalanceDao.getAll()
            for (entity in all) {
                val profile = BalanceprofileConverter.deserialize(entity)
                if (profile.bucketForReason(fullReason) != null) {
                    val cleaned = profile.withoutReason(fullReason)
                    helperBalanceDao.update(BalanceprofileConverter.serialize(cleaned))
                }
            }
        }
    }

    suspend fun renameReasonInAllProfiles(oldFullReason: String, newFullReason: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val all = helperBalanceDao.getAll()
            for (entity in all) {
                val profile = BalanceprofileConverter.deserialize(entity)
                if (profile.bucketForReason(oldFullReason) != null) {
                    val updated = profile.replacingReason(oldFullReason, newFullReason)
                    helperBalanceDao.update(BalanceprofileConverter.serialize(updated))
                }
            }
        }
    }
}
