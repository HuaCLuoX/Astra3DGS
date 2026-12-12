package com.huac.picomemory.content

import android.content.Context
import androidx.core.content.edit
import com.pico.spatial.core.math.Vector3

class PoseStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("picomemory", 0)

    fun load(): Vector3? {
        if (!prefs.contains(KEY_X) || !prefs.contains(KEY_Y) || !prefs.contains(KEY_Z)) {
            return null
        }
        return Vector3(
            prefs.getFloat(KEY_X, 0f),
            prefs.getFloat(KEY_Y, 0f),
            prefs.getFloat(KEY_Z, 0f),
        )
    }

    fun save(position: Vector3) {
        prefs.edit {
            putFloat(KEY_X, position.x)
            putFloat(KEY_Y, position.y)
            putFloat(KEY_Z, position.z)
        }
    }

    private companion object {
        const val KEY_X = "px"
        const val KEY_Y = "py"
        const val KEY_Z = "pz"
    }
}
