package com.mylearn.tracker.data.db

/**
 * What identifies a Tomo database well enough to tell a real restore from an empty database that merely
 * has the same tables (ported from mobile/src/db/fingerprint.ts).
 */
data class Fingerprint(val plans: Long, val deviceId: String?) {
    companion object {
        fun of(db: Db): Fingerprint {
            val plans = db.first("SELECT COUNT(*) AS n FROM learning_plan")?.long("n") ?: 0
            val deviceId = runCatching {
                db.first("SELECT value FROM app_meta WHERE key = 'device_id'")?.stringOrNull("value")
            }.getOrNull()
            return Fingerprint(plans, deviceId)
        }
    }

    /**
     * The data now on the phone is the data that was in the backup (this is the expected one).
     * An older backup may have no device id: then only the plans are compared.
     */
    fun sameData(actual: Fingerprint): Boolean {
        if (plans != actual.plans) return false
        return deviceId == null || deviceId == actual.deviceId
    }
}
