package com.grannyapp.bus

import android.content.Context
import org.osmdroid.config.Configuration
import java.io.File

object OsmSetup {
    fun init(ctx: Context) {
        val conf = Configuration.getInstance()
        conf.userAgentValue = ctx.packageName
        val base = File(ctx.cacheDir, "osmdroid")
        conf.osmdroidBasePath = base
        conf.osmdroidTileCache = File(base, "tiles")
    }
}
