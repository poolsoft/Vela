package app.vela.carlauncher.aa

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.MotionEvent
import android.view.Surface
import com.andrerinas.openheadunit.embed.IHeadUnitEmbedCallback
import com.andrerinas.openheadunit.embed.IHeadUnitEmbedService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AaEmbedDurumu(
    val uygulamaKurulu: Boolean = false,
    val servisBagli: Boolean = false,
    val oturumDurumu: String = "disconnected",
    val aktarim: String = "unknown",
    val videoGenislik: Int = 0,
    val videoYukseklik: Int = 0
) {
    val yansitiyorMu: Boolean get() = oturumDurumu == "projecting"
}

class AaEmbedClient private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val anaHandler = Handler(Looper.getMainLooper())

    private val _durum = MutableStateFlow(
        AaEmbedDurumu(uygulamaKurulu = AaKontrol.kuruluMu(appContext))
    )
    val durum: StateFlow<AaEmbedDurumu> = _durum.asStateFlow()

    @Volatile
    private var service: IHeadUnitEmbedService? = null

    @Volatile
    private var baglaniyor = false

    @Volatile
    private var aktifIstek = false

    @Volatile
    private var surfaceBagli = false

    private var bekleyenSurface: Surface? = null
    private var bekleyenGenislik = 0
    private var bekleyenYukseklik = 0
    private var bekleyenDpi = 0

    private val deathRecipient = IBinder.DeathRecipient {
        anaHandler.post {
            service = null
            surfaceBagli = false
            baglaniyor = false
            _durum.update {
                it.copy(
                    servisBagli = false,
                    oturumDurumu = "disconnected",
                    aktarim = "unknown"
                )
            }
            if (aktifIstek) {
                anaHandler.postDelayed({ baglan() }, 1500L)
            }
        }
    }

    private val embedCallback = object : IHeadUnitEmbedCallback.Stub() {
        override fun onSessionStateChanged(state: String?, transport: String?) {
            _durum.update {
                it.copy(
                    oturumDurumu = state ?: "disconnected",
                    aktarim = transport ?: "unknown"
                )
            }
        }

        override fun onVideoSizeChanged(width: Int, height: Int) {
            _durum.update {
                it.copy(videoGenislik = width, videoYukseklik = height)
            }
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            baglaniyor = false
            if (binder == null) return
            val stub = IHeadUnitEmbedService.Stub.asInterface(binder)
            service = stub
            runCatching { binder.linkToDeath(deathRecipient, 0) }
            runCatching { stub.registerCallback(embedCallback) }
            val mevcutDurum = runCatching { stub.sessionState }.getOrNull() ?: "disconnected"
            _durum.update {
                it.copy(
                    uygulamaKurulu = true,
                    servisBagli = true,
                    oturumDurumu = mevcutDurum
                )
            }
            val s = bekleyenSurface
            if (s != null && s.isValid && bekleyenGenislik > 0 && bekleyenYukseklik > 0) {
                val ok = runCatching {
                    stub.attachSurface(s, bekleyenGenislik, bekleyenYukseklik, bekleyenDpi)
                }.getOrDefault(false)
                surfaceBagli = ok
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            baglaniyor = false
            surfaceBagli = false
            _durum.update {
                it.copy(
                    servisBagli = false,
                    oturumDurumu = "disconnected",
                    aktarim = "unknown"
                )
            }
        }
    }

    fun baglan() {
        val kurulu = AaKontrol.kuruluMu(appContext)
        _durum.update { it.copy(uygulamaKurulu = kurulu) }
        if (!kurulu) return
        aktifIstek = true
        if (service != null || baglaniyor) return
        baglaniyor = true
        val intent = Intent(ACTION_BIND_EMBED).setPackage(AaKontrol.PAKET_ADI)
        val ok = runCatching {
            appContext.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }.getOrDefault(false)
        if (!ok) {
            baglaniyor = false
        }
    }

    fun baglantiyiKapat() {
        aktifIstek = false
        anaHandler.removeCallbacksAndMessages(null)
        detachSurface()
        val s = service
        service = null
        baglaniyor = false
        if (s != null) {
            runCatching { s.unregisterCallback(embedCallback) }
            runCatching { s.asBinder().unlinkToDeath(deathRecipient, 0) }
            runCatching { appContext.unbindService(serviceConnection) }
        }
        _durum.update {
            it.copy(
                servisBagli = false,
                oturumDurumu = "disconnected",
                aktarim = "unknown"
            )
        }
    }

    fun attachSurface(surface: Surface, width: Int, height: Int, densityDpi: Int) {
        bekleyenSurface = surface
        bekleyenGenislik = width
        bekleyenYukseklik = height
        bekleyenDpi = densityDpi
        val s = service
        if (s == null) {
            baglan()
            return
        }
        if (width > 0 && height > 0 && surface.isValid) {
            val ok = runCatching { s.attachSurface(surface, width, height, densityDpi) }.getOrDefault(false)
            surfaceBagli = ok
        }
    }

    fun resizeSurface(width: Int, height: Int, densityDpi: Int) {
        bekleyenGenislik = width
        bekleyenYukseklik = height
        bekleyenDpi = densityDpi
        val s = service ?: return
        if (!surfaceBagli) {
            val surface = bekleyenSurface ?: return
            if (surface.isValid && width > 0 && height > 0) {
                surfaceBagli = runCatching { s.attachSurface(surface, width, height, densityDpi) }.getOrDefault(false)
            }
        } else if (width > 0 && height > 0) {
            runCatching { s.resizeSurface(width, height, densityDpi) }
        }
    }

    fun detachSurface() {
        bekleyenSurface = null
        bekleyenGenislik = 0
        bekleyenYukseklik = 0
        bekleyenDpi = 0
        surfaceBagli = false
        val s = service ?: return
        runCatching { s.detachSurface() }
    }

    fun sendMotionEvent(event: MotionEvent): Boolean {
        val s = service ?: return false
        val count = event.pointerCount
        if (count <= 0) return false
        val ids = IntArray(count)
        val xs = FloatArray(count)
        val ys = FloatArray(count)
        for (i in 0 until count) {
            ids[i] = event.getPointerId(i)
            xs[i] = event.getX(i)
            ys[i] = event.getY(i)
        }
        return runCatching {
            s.sendTouch(event.action, event.actionIndex, ids, xs, ys, event.eventTime)
        }.getOrDefault(false)
    }

    companion object {
        private const val ACTION_BIND_EMBED = "com.andrerinas.openheadunit.embed.BIND_EMBED"

        @Volatile
        private var instance: AaEmbedClient? = null

        fun getInstance(context: Context): AaEmbedClient {
            return instance ?: synchronized(this) {
                instance ?: AaEmbedClient(context).also { instance = it }
            }
        }
    }
}
