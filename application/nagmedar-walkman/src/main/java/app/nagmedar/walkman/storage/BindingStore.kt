/*
 * Nağmedar 1.5.0: from Walkman Sync (app/src/main/kotlin/com/walkmansync/storage/BindingStore.kt), the owner's own app.
 */
package app.nagmedar.walkman.storage

import android.content.Context
import android.content.SharedPreferences
import app.nagmedar.walkman.model.VolumeBinding
import app.nagmedar.walkman.model.VolumeId
import app.nagmedar.walkman.model.VolumeRole

/**
 * Rol bağlamalarının kalıcı deposu (SharedPreferences "walkman_volume_bindings"). Kimlik = volume UUID + SAF ağaç URI.
 * Bozuk/uyumsuz kayıt sessizce silinir ve "bağlı değil" sayılır.
 * 1.6.0: the file is opened at its first use, on the registry's I/O threads: the store is made with the graph, on the main thread.
 */
internal class BindingStore(context: Context) {
    private val app: Context = context.applicationContext
    private val prefs: SharedPreferences by lazy { app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    @Synchronized
    fun get(role: VolumeRole): VolumeBinding? {
        val uuid = prefs.getString(key(role, "uuid"), null) ?: return null
        val uri = prefs.getString(key(role, "uri"), null)
        val docId = prefs.getString(key(role, "docId"), null)
        val volume = VolumeId.of(uuid)
        if (volume == null || uri == null || docId == null) {
            clear(role)
            return null
        }
        return try {
            VolumeBinding(
                role = role,
                volume = volume,
                treeUri = uri,
                treeDocId = docId,
                label = prefs.getString(key(role, "label"), null) ?: volume.uuid,
                boundAtMillis = prefs.getLong(key(role, "boundAt"), 0L),
            )
        } catch (e: IllegalArgumentException) {
            clear(role)
            null
        }
    }

    @Synchronized
    fun put(binding: VolumeBinding) {
        val r = binding.role
        prefs.edit()
            .putString(key(r, "uuid"), binding.volume.uuid)
            .putString(key(r, "uri"), binding.treeUri)
            .putString(key(r, "docId"), binding.treeDocId)
            .putString(key(r, "label"), binding.label)
            .putLong(key(r, "boundAt"), binding.boundAtMillis)
            .commit()
    }

    @Synchronized
    fun clear(role: VolumeRole) {
        prefs.edit()
            .remove(key(role, "uuid")).remove(key(role, "uri")).remove(key(role, "docId"))
            .remove(key(role, "label")).remove(key(role, "boundAt"))
            .commit()
    }

    private fun key(role: VolumeRole, field: String) = "${role.name.lowercase()}_$field"

    private companion object {
        const val PREFS_NAME = "walkman_volume_bindings"
    }
}
