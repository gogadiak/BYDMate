package com.bydmate.app.data.repository

import com.bydmate.app.data.local.dao.ChargeDao
import com.bydmate.app.data.local.entity.ChargeEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChargeRepository @Inject constructor(
    private val chargeDao: ChargeDao,
) {
    suspend fun insertCharge(charge: ChargeEntity): Long = chargeDao.insert(charge)

    suspend fun getChargeById(id: Long): ChargeEntity? = chargeDao.getById(id)

    suspend fun getCompletedSince(since: Long): List<ChargeEntity> =
        chargeDao.getCompletedSince(since)

    suspend fun hasLegacyCharges(): Boolean = chargeDao.hasLegacyCharges()

    suspend fun deleteEmpty(): Int = chargeDao.deleteEmpty()

}
