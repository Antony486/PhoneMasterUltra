package com.phonemaster.ultra

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.phonemaster.ultra.core.data.local.PhoneMasterDatabase
import com.phonemaster.ultra.core.data.local.dao.AppLockDao
import com.phonemaster.ultra.core.data.local.dao.BlockedNumberDao
import com.phonemaster.ultra.core.data.local.dao.VaultFileDao
import com.phonemaster.ultra.core.data.local.entities.BlockedNumberEntity
import com.phonemaster.ultra.core.data.local.entities.LockedAppEntity
import com.phonemaster.ultra.core.data.local.entities.VaultFileEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLockDaoTest {

    private lateinit var db: PhoneMasterDatabase
    private lateinit var dao: AppLockDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PhoneMasterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.appLockDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun insertAndRetrieve() = runTest {
        val entity = LockedAppEntity(packageName = "com.example.app", appName = "Example App")
        dao.upsertLockedApp(entity)
        val result = dao.getLockedApp("com.example.app")
        assertNotNull(result)
        assertEquals("Example App", result!!.appName)
    }

    @Test
    fun isAppLocked_returnsTrue() = runTest {
        dao.upsertLockedApp(LockedAppEntity(packageName = "com.locked", appName = "Locked"))
        assertTrue(dao.isAppLocked("com.locked"))
    }

    @Test
    fun isAppLocked_returnsFalse_whenNotAdded() = runTest {
        assertFalse(dao.isAppLocked("com.notlocked"))
    }

    @Test
    fun setLocked_false_makesNotLocked() = runTest {
        dao.upsertLockedApp(LockedAppEntity(packageName = "com.toggle", appName = "Toggle"))
        dao.setLocked("com.toggle", false)
        assertFalse(dao.isAppLocked("com.toggle"))
    }

    @Test
    fun deleteLockedApp_removesEntry() = runTest {
        dao.upsertLockedApp(LockedAppEntity(packageName = "com.delete", appName = "Delete"))
        dao.deleteLockedApp("com.delete")
        assertNull(dao.getLockedApp("com.delete"))
    }

    @Test
    fun getAllLockedPackages_returnsOnlyLocked() = runTest {
        dao.upsertLockedApp(LockedAppEntity(packageName = "com.a", appName = "A", isLocked = true))
        dao.upsertLockedApp(LockedAppEntity(packageName = "com.b", appName = "B", isLocked = false))
        val pkgs = dao.getAllLockedPackages()
        assertTrue(pkgs.contains("com.a"))
        assertFalse(pkgs.contains("com.b"))
    }

    @Test
    fun upsert_updatesExisting() = runTest {
        dao.upsertLockedApp(LockedAppEntity(packageName = "com.up", appName = "Old Name"))
        dao.upsertLockedApp(LockedAppEntity(packageName = "com.up", appName = "New Name"))
        assertEquals("New Name", dao.getLockedApp("com.up")?.appName)
    }

    @Test
    fun flowEmitsUpdates() = runTest {
        dao.getAllLockedApps().test {
            val initial = awaitItem()
            assertTrue(initial.isEmpty())
            dao.upsertLockedApp(LockedAppEntity(packageName = "com.flow", appName = "Flow"))
            val updated = awaitItem()
            assertEquals(1, updated.size)
            cancelAndConsumeRemainingEvents()
        }
    }
}

@RunWith(AndroidJUnit4::class)
class BlockedNumberDaoTest {

    private lateinit var db: PhoneMasterDatabase
    private lateinit var dao: BlockedNumberDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PhoneMasterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.blockedNumberDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun insert_and_isBlocked() = runTest {
        dao.insert(BlockedNumberEntity(number = "+254700000001"))
        assertTrue(dao.isNumberBlocked("+254700000001"))
    }

    @Test
    fun isNumberBlocked_false_for_unknown() = runTest {
        assertFalse(dao.isNumberBlocked("+0000000000"))
    }

    @Test
    fun deleteById_removes_entry() = runTest {
        val id = dao.run {
            insert(BlockedNumberEntity(number = "+100"))
            // get generated id via flow
        }
        dao.deleteByNumber("+100")
        assertFalse(dao.isNumberBlocked("+100"))
    }

    @Test
    fun deleteAll_empties_table() = runTest {
        dao.insert(BlockedNumberEntity(number = "+1"))
        dao.insert(BlockedNumberEntity(number = "+2"))
        dao.deleteAll()
        dao.getAllBlockedNumbers().test {
            val items = awaitItem()
            assertTrue(items.isEmpty())
            cancelAndConsumeRemainingEvents()
        }
    }
}

@RunWith(AndroidJUnit4::class)
class VaultFileDaoTest {

    private lateinit var db: PhoneMasterDatabase
    private lateinit var dao: VaultFileDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PhoneMasterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.vaultFileDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun insert_and_retrieve() = runTest {
        val entity = VaultFileEntity(
            originalPath = "/sdcard/photo.jpg",
            vaultPath    = "/data/vault/abc.vault",
            name         = "abc",
            sizeBytes    = 1024L,
            fileType     = "IMAGE",
        )
        val id = dao.insert(entity)
        assertTrue(id > 0)
    }

    @Test
    fun getTotalVaultSize_sums_correctly() = runTest {
        dao.insert(VaultFileEntity("/a", "/v/a", "a", 1000L, "IMAGE"))
        dao.insert(VaultFileEntity("/b", "/v/b", "b", 2000L, "VIDEO"))
        assertEquals(3000L, dao.getTotalVaultSize())
    }

    @Test
    fun deleteById_removes_file() = runTest {
        val id = dao.insert(VaultFileEntity("/c", "/v/c", "c", 500L, "IMAGE"))
        dao.deleteById(id)
        assertEquals(null, dao.getTotalVaultSize())
    }

    @Test
    fun getVaultFilesByType_filters_correctly() = runTest {
        dao.insert(VaultFileEntity("/img", "/v/img", "img", 100L, "IMAGE"))
        dao.insert(VaultFileEntity("/vid", "/v/vid", "vid", 200L, "VIDEO"))
        dao.getVaultFilesByType("IMAGE").test {
            val images = awaitItem()
            assertEquals(1, images.size)
            assertEquals("IMAGE", images.first().fileType)
            cancelAndConsumeRemainingEvents()
        }
    }
}
