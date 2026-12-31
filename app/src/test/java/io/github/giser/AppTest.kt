package io.github.giser

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.AudioManager
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings
import java.io.File
import java.time.Duration

/** Menjalankan layanan dan layar secara simulasi. Bukan pengganti uji di HP. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class AppTest {
    private val app: Context = RuntimeEnvironment.getApplication()
    private val audio = app.getSystemService(AudioManager::class.java)
    private val store = Store(app)
    private var controller: ServiceController<StripService>? = null

    @Before fun allowOverlay() = ShadowSettings.setCanDrawOverlays(true)
    @After fun stop() { controller?.destroy() }

    private fun service(): StripService {
        store.enabled = true
        controller = Robolectric.buildService(StripService::class.java, Intent().putExtra("reason", "tes"))
            .create().startCommand(0, 1)
        return controller!!.get()
    }

    private fun View.touch(action: Int, y: Float, x: Float = 5f) {
        val t = SystemClock.uptimeMillis()
        val e = MotionEvent.obtain(t, t, action, x, y, 0)
        dispatchTouchEvent(e)
        e.recycle()
    }

    private fun elapse(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    @Test fun volumeOnlyChangesAfterHold() {
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 5, 0)
        store.holdMs = 300
        val strip = service().stripView(Side.RIGHT)!!
        strip.touch(MotionEvent.ACTION_DOWN, 500f)
        elapse(200)
        strip.touch(MotionEvent.ACTION_MOVE, 300f)
        assertEquals("belum lewat jeda", 5, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
        elapse(150)
        assertEquals("aktif saja tidak mengubah volume", 5, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
        strip.touch(MotionEvent.ACTION_MOVE, 220f)
        assertEquals(7, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
        strip.touch(MotionEvent.ACTION_UP, 220f)
    }

    @Test fun sidewaysSwipeIsIgnored() {
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 5, 0)
        val strip = service().stripView(Side.RIGHT)!!
        strip.touch(MotionEvent.ACTION_DOWN, 500f)
        strip.touch(MotionEvent.ACTION_MOVE, 500f, -200f)
        elapse(500)
        strip.touch(MotionEvent.ACTION_MOVE, 200f, -200f)
        assertEquals(5, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
    }

    private fun allowWrite(on: Boolean) = shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(
        AppOpsManager.OPSTR_WRITE_SETTINGS, Process.myUid(), app.packageName,
        if (on) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_ERRORED
    )

    private var brightness
        get() = Settings.System.getInt(app.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        set(v) { Settings.System.putInt(app.contentResolver, Settings.System.SCREEN_BRIGHTNESS, v) }

    private fun brightnessStrip(): View {
        store.setSide(Side.LEFT, store.side(Side.LEFT).copy(on = true, sound = Sound.BRIGHTNESS))
        return service().stripView(Side.LEFT)!!
    }

    @Test fun eachSideControlsItsOwnTarget() {
        allowWrite(true)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 5, 0)
        brightness = 100
        val strip = brightnessStrip()
        strip.touch(MotionEvent.ACTION_DOWN, 500f)
        elapse(200)
        strip.touch(MotionEvent.ACTION_MOVE, 460f)
        val up = brightness
        assertTrue("naik: $up", up in 101..160)
        strip.touch(MotionEvent.ACTION_MOVE, 500f)
        assertEquals("kembali ke posisi awal", 100, brightness)
        strip.touch(MotionEvent.ACTION_MOVE, 5000f)
        assertEquals("tidak pernah gelap total", Brightness.MIN, brightness)
        assertEquals("volume tidak ikut", 5, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
    }

    @Test fun brightnessNeedsPermission() {
        allowWrite(false)
        brightness = 100
        val strip = brightnessStrip()
        strip.touch(MotionEvent.ACTION_DOWN, 500f)
        elapse(200)
        strip.touch(MotionEvent.ACTION_MOVE, 300f)
        assertEquals(100, brightness)
        assertTrue(TestLog.read(app).contains("izin Ubah setelan sistem belum ada"))
    }

    @Test fun oldAlarmBecomesBrightness() {
        app.getSharedPreferences("giser", Context.MODE_PRIVATE).edit().putString("LEFT.sound", "ALARM").commit()
        assertEquals(Sound.BRIGHTNESS, Store(app).side(Side.LEFT).sound)
    }

    @Test fun quickUpAndDownIsNotAProblem() {
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 7, 0)
        val strip = service().stripView(Side.RIGHT)!!
        strip.touch(MotionEvent.ACTION_DOWN, 500f)
        elapse(200)
        strip.touch(MotionEvent.ACTION_MOVE, 460f)
        elapse(9)
        strip.touch(MotionEvent.ACTION_MOVE, 500f)
        elapse(400)
        assertEquals(7, audio.getStreamVolume(AudioManager.STREAM_MUSIC))
        assertFalse(TestLog.read(app).contains("MASALAH"))
    }

    @Test fun ignoredVolumeIsLogged() {
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 7, 0)
        val strip = service().stripView(Side.RIGHT)!!
        strip.touch(MotionEvent.ACTION_DOWN, 500f)
        elapse(200)
        strip.touch(MotionEvent.ACTION_MOVE, 460f)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 7, 0)
        elapse(400)
        assertTrue(TestLog.read(app).contains("MASALAH: volume 7, seharusnya 8"))
    }

    @Test fun disabledSideHasNoWindow() {
        val s = service()
        assertNull(s.stripView(Side.LEFT))
        assertNotNull(s.stripView(Side.RIGHT))
        store.setSide(Side.RIGHT, store.side(Side.RIGHT).copy(on = false))
        s.refresh(false)
        assertNull(s.stripView(Side.RIGHT))
    }

    @Test fun oldSettingsMoveToRightSide() {
        app.getSharedPreferences("giser", Context.MODE_PRIVATE).edit()
            .putInt("thickness", 18).putInt("length", 40).putInt("center", 50).putBoolean("haptic", false).commit()
        assertEquals(SideConfig(true, Sound.MEDIA, 18, 40, 50), Store(app).side(Side.RIGHT))
        assertEquals(0, Store(app).vibration)
    }

    @Test fun screenLight() = shot("terang")

    @Test @Config(qualifiers = "w411dp-h891dp-night-xhdpi") fun screenDark() = shot("gelap")

    @Test fun screenBrightnessNoAccess() {
        allowWrite(false)
        store.setSide(Side.RIGHT, store.side(Side.RIGHT).copy(sound = Sound.BRIGHTNESS))
        shot("kecerahan")
    }

    @Test fun screenFirstRun() { ShadowSettings.setCanDrawOverlays(false); shot("pertama") }

    @Test @Config(qualifiers = "w360dp-h780dp-xhdpi", fontScale = 1.3f) fun screenSmallLargeText() = shot("huruf-besar")

    /** Menyimpan gambar seluruh halaman ke app/build/shots untuk diperiksa mata. */
    private fun shot(name: String) {
        if (Settings.canDrawOverlays(app)) service()
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val scroll = a.findViewById<FrameLayout>(android.R.id.content).getChildAt(0) as ViewGroup
        val content = scroll.getChildAt(0)
        val pad = 40
        val bmp = Bitmap.createBitmap(content.width + 2 * pad, content.height + 2 * pad, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(a.getColor(R.color.page))
        c.translate(pad.toFloat(), pad.toFloat())
        content.draw(c)
        assertTrue(content.height > 1000)
        val dir = File("build/shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
