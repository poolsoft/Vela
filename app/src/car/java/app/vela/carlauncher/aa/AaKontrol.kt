package app.vela.carlauncher.aa

import android.content.ComponentName
import android.content.Context
import android.content.Intent

object AaKontrol {
    const val PAKET_ADI = "com.andrerinas.headunitrevived"
    const val ALICI_SINIFI = "com.andrerinas.openheadunit.automation.AutomationReceiver"

    const val ACTION_START_WIRELESS = "com.andrerinas.openheadunit.ACTION_START_WIRELESS"
    const val ACTION_CONNECT = "com.andrerinas.openheadunit.ACTION_CONNECT"
    const val ACTION_DISCONNECT = "com.andrerinas.openheadunit.ACTION_DISCONNECT"
    const val ACTION_STOP_SERVICE = "com.andrerinas.openheadunit.ACTION_STOP_SERVICE"
    const val ACTION_RAISE_PROJECTION = "com.andrerinas.openheadunit.ACTION_RAISE_PROJECTION"
    const val ACTION_SET_NIGHT_MODE = "com.andrerinas.openheadunit.ACTION_SET_NIGHT_MODE"

    fun kuruluMu(context: Context): Boolean = runCatching {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(PAKET_ADI, 0)
        true
    }.getOrDefault(false)

    fun kablosuzBaslat(context: Context) {
        komutGonder(context, ACTION_START_WIRELESS)
    }

    fun baglanArkaPlanda(context: Context) {
        komutGonder(context, ACTION_CONNECT) {
            putExtra("no_ui", true)
        }
    }

    fun baglantiyiKes(context: Context) {
        komutGonder(context, ACTION_DISCONNECT)
    }

    fun servisiDurdur(context: Context) {
        komutGonder(context, ACTION_STOP_SERVICE)
    }

    fun tamEkranAc(context: Context) {
        komutGonder(context, ACTION_RAISE_PROJECTION)
    }

    fun geceModuAyarla(context: Context, mod: String) {
        komutGonder(context, ACTION_SET_NIGHT_MODE) {
            putExtra("state", mod)
        }
    }

    fun uygulamaAyarlariniAc(context: Context): Boolean = runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(PAKET_ADI) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    private inline fun komutGonder(context: Context, action: String, extras: Intent.() -> Unit = {}) {
        runCatching {
            val intent = Intent(action).apply {
                component = ComponentName(PAKET_ADI, ALICI_SINIFI)
                setPackage(PAKET_ADI)
                extras()
            }
            context.sendBroadcast(intent)
        }
    }
}
