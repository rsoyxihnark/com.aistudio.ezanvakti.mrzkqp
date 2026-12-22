package com.example.data.repository

import com.example.data.local.ZikirDao
import com.example.data.local.ZikirSessionEntity
import com.example.domain.DuaZikirCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ZikirRepository(private val dao: ZikirDao) {

    private val mutex = Mutex()

    val sessionsFlow: Flow<List<ZikirSessionEntity>> = dao.observeAll()

    suspend fun increment(dhikrId: String, target: Int): Boolean = mutex.withLock {
        val current = dao.getById(dhikrId)
        val defaultTarget = DuaZikirCatalog.dhikrPresets.firstOrNull { it.id == dhikrId }?.defaultTarget ?: 33
        val effectiveTarget = current?.targetCount ?: if (target >= 0) target else defaultTarget
        val nextCount = (current?.currentCount ?: 0) + 1
        val reachedTarget = effectiveTarget > 0 && nextCount > 0 && nextCount % effectiveTarget == 0
        val entity = ZikirSessionEntity(
            dhikrId = dhikrId,
            currentCount = nextCount,
            targetCount = effectiveTarget,
            lifetimeCount = (current?.lifetimeCount ?: 0L) + 1L,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(entity)
        reachedTarget
    }

    suspend fun decrement(dhikrId: String) = mutex.withLock {
        val current = dao.getById(dhikrId) ?: return@withLock
        if (current.currentCount <= 0) return@withLock
        val entity = current.copy(
            currentCount = current.currentCount - 1,
            lifetimeCount = (current.lifetimeCount - 1L).coerceAtLeast(0L),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(entity)
    }

    suspend fun resetCurrent(dhikrId: String, target: Int) = mutex.withLock {
        val current = dao.getById(dhikrId)
        val entity = ZikirSessionEntity(
            dhikrId = dhikrId,
            currentCount = 0,
            targetCount = target.coerceAtLeast(0),
            lifetimeCount = current?.lifetimeCount ?: 0L,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(entity)
    }

    suspend fun updateTarget(dhikrId: String, newTarget: Int) = mutex.withLock {
        val current = dao.getById(dhikrId)
        val entity = ZikirSessionEntity(
            dhikrId = dhikrId,
            currentCount = current?.currentCount ?: 0,
            targetCount = newTarget.coerceAtLeast(0),
            lifetimeCount = current?.lifetimeCount ?: 0L,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(entity)
    }
}
