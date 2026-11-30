package com.grannyapp.bus

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.animation.LinearInterpolator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.grannyapp.Geo
import com.grannyapp.LatLon
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.Marker
import kotlin.math.ceil
import kotlin.math.max

/** How long a bus takes to glide to its new position; close to the refresh time so it looks continuous. */
const val GLIDE_MS = 12_000L

/**
 * The live map: OpenStreetMap tiles (no key needed), Granny's position,
 * nearby stops and buses that glide smoothly between updates.
 */
@Composable
fun LiveBusMap(
    buses: List<LiveBus>,
    me: LatLon?,
    stops: List<BusStop>,
    myStop: BusStop?,
    recentre: Int,
    onStopTapped: (BusStop) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val holder = remember { MapHolder(ctx) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val tapped by rememberUpdatedState(onStopTapped)

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> holder.map.onResume()
                Lifecycle.Event.ON_PAUSE -> holder.map.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            holder.dispose()
        }
    }

    AndroidView(factory = { holder.map }, modifier = modifier)

    LaunchedEffect(buses) { holder.showBuses(buses) }
    LaunchedEffect(me) { holder.showMe(me) }
    LaunchedEffect(stops, myStop) { holder.showStops(stops, myStop) { tapped(it) } }
    LaunchedEffect(myStop, me) { holder.centreOnceOn(myStop?.pos ?: me) }
    LaunchedEffect(recentre) { if (recentre > 0) (me ?: myStop?.pos)?.let { holder.centreOn(it) } }
}

class MapHolder(ctx: Context) {
    private val icons = MarkerIcons(ctx)

    val map: MapView = MapView(ctx).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        setTilesScaledToDpi(true) // bigger street names
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.ALWAYS)
        controller.setZoom(15.0)
        controller.setCenter(GeoPoint(Geo.LONGRIDGE.lat, Geo.LONGRIDGE.lon))
    }

    private val stopLayer = FolderOverlay()
    private val busLayer = FolderOverlay()
    private val meLayer = FolderOverlay()
    private val busMarkers = HashMap<String, Marker>()
    private val animators = HashMap<String, ValueAnimator>()
    private var meMarker: Marker? = null
    private var centred = false

    init {
        // Order matters: stops underneath, then buses, then Granny on top.
        map.overlays.add(stopLayer)
        map.overlays.add(busLayer)
        map.overlays.add(meLayer)
    }

    fun showBuses(buses: List<LiveBus>) {
        val seen = HashSet<String>()
        for (b in buses) {
            seen += b.id
            val target = GeoPoint(b.pos.lat, b.pos.lon)
            val existing = busMarkers[b.id]
            if (existing == null) {
                val m = Marker(map).apply {
                    position = target
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    setIcon(icons.bus(b.line))
                    relatedObject = b.line
                    title = "Bus ${b.line}"
                    snippet = b.destination?.let { "to $it" } ?: ""
                }
                busLayer.add(m)
                busMarkers[b.id] = m
            } else {
                if (existing.relatedObject != b.line) {
                    existing.setIcon(icons.bus(b.line))
                    existing.relatedObject = b.line
                    existing.title = "Bus ${b.line}"
                }
                existing.snippet = b.destination?.let { "to $it" } ?: ""
                glide(b.id, existing, target)
            }
        }
        val gone = busMarkers.keys.filter { it !in seen }
        for (id in gone) {
            animators.remove(id)?.cancel()
            busMarkers.remove(id)?.let {
                it.closeInfoWindow()
                busLayer.remove(it)
            }
        }
        map.invalidate()
    }

    private fun glide(id: String, m: Marker, target: GeoPoint) {
        animators.remove(id)?.cancel()
        val from = GeoPoint(m.position.latitude, m.position.longitude)
        val jump = from.distanceToAsDouble(target)
        if (jump < 1.0) return
        if (jump > 5_000) { // a big jump means missed updates; don't slide across the county
            m.position = target
            return
        }
        val anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = GLIDE_MS
            interpolator = LinearInterpolator()
            addUpdateListener { va ->
                val f = va.animatedFraction.toDouble()
                m.position = GeoPoint(
                    from.latitude + (target.latitude - from.latitude) * f,
                    from.longitude + (target.longitude - from.longitude) * f,
                )
                map.postInvalidate()
            }
        }
        animators[id] = anim
        anim.start()
    }

    fun showMe(me: LatLon?) {
        if (me == null) return
        val p = GeoPoint(me.lat, me.lon)
        val m = meMarker ?: Marker(map).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setIcon(icons.me())
            title = "You are here"
            meLayer.add(this)
            meMarker = this
        }
        m.position = p
        map.invalidate()
    }

    fun showStops(stops: List<BusStop>, myStop: BusStop?, onTap: (BusStop) -> Unit) {
        stopLayer.items.toList().forEach { (it as? Marker)?.closeInfoWindow(); stopLayer.remove(it) }
        for (s in stops) {
            val mine = s.atco == myStop?.atco
            val m = Marker(map).apply {
                position = GeoPoint(s.pos.lat, s.pos.lon)
                setAnchor(Marker.ANCHOR_CENTER, if (mine) Marker.ANCHOR_BOTTOM else Marker.ANCHOR_CENTER)
                setIcon(icons.stop(mine))
                title = s.label
                setOnMarkerClickListener { _, _ ->
                    onTap(s)
                    true
                }
            }
            stopLayer.add(m)
        }
        map.invalidate()
    }

    fun centreOnceOn(p: LatLon?) {
        if (centred || p == null) return
        centred = true
        map.controller.setZoom(16.0)
        map.controller.setCenter(GeoPoint(p.lat, p.lon))
    }

    fun centreOn(p: LatLon) {
        centred = true
        map.controller.setZoom(16.0)
        map.controller.animateTo(GeoPoint(p.lat, p.lon))
    }

    fun dispose() {
        animators.values.forEach { it.cancel() }
        animators.clear()
        map.onDetach()
    }
}

/** Draws the map pins: a red badge with the route number, stop signs, and a blue "you" dot. */
class MarkerIcons(private val ctx: Context) {
    private val d = ctx.resources.displayMetrics.density
    private val cache = HashMap<String, Drawable>()

    fun bus(line: String): Drawable = cache.getOrPut("bus:$line") { badge(line, 0xFFC62828.toInt(), 20f) }

    fun stop(mine: Boolean): Drawable = cache.getOrPut("stop:$mine") {
        if (mine) badge("🚏 My stop", 0xFFFFD600.toInt(), 18f, android.graphics.Color.BLACK)
        else badge("🚏", 0xFF1565C0.toInt(), 13f)
    }

    fun me(): Drawable = cache.getOrPut("me") {
        val size = (30 * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = size / 2f
        c.drawCircle(r, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x551E88E5 })
        c.drawCircle(r, r, r * 0.55f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
        c.drawCircle(r, r, r * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E88E5.toInt() })
        BitmapDrawable(ctx.resources, bmp)
    }

    private fun badge(text: String, bg: Int, sizeSp: Float, fg: Int = android.graphics.Color.WHITE): Drawable {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            textSize = sizeSp * d
            typeface = Typeface.DEFAULT_BOLD
        }
        val fm = tp.fontMetrics
        val padH = 8 * d
        val padV = 4 * d
        val w = max(tp.measureText(text) + 2 * padH, 30 * d)
        val h = (fm.descent - fm.ascent) + 2 * padV
        val bmp = Bitmap.createBitmap(ceil(w).toInt(), ceil(h).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val inset = 1.5f * d
        val rect = RectF(inset, inset, bmp.width - inset, bmp.height - inset)
        c.drawRoundRect(rect, 8 * d, 8 * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
        c.drawRoundRect(rect, 8 * d, 8 * d, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f * d
            color = android.graphics.Color.WHITE
        })
        c.drawText(text, (bmp.width - tp.measureText(text)) / 2f, padV - fm.ascent, tp)
        return BitmapDrawable(ctx.resources, bmp)
    }
}
