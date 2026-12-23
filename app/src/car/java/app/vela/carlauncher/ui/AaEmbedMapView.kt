package app.vela.carlauncher.ui

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.vela.carlauncher.aa.AaEmbedClient
import app.vela.carlauncher.aa.AaKontrol

@Composable
fun AaEmbedMapView(
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val client = remember(context) { AaEmbedClient.getInstance(context) }
    val durum by client.durum.collectAsState()

    DisposableEffect(client) {
        client.baglan()
        onDispose {
            client.detachSurface()
            client.baglantiyiKapat()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            if (width > 0 && height > 0) {
                                client.attachSurface(
                                    holder.surface,
                                    width,
                                    height,
                                    resources.displayMetrics.densityDpi
                                )
                            }
                        }

                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
                            client.resizeSurface(w, h, resources.displayMetrics.densityDpi)
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            client.detachSurface()
                        }
                    })
                    setOnTouchListener { v, event ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        client.sendMotionEvent(event)
                        true
                    }
                }
            }
        )

        if (!durum.yansitiyorMu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE60B0F17)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF151C28),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .padding(20.dp)
                        .widthIn(max = 460.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Android Auto (Open Headunit)",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        val durumMetni = if (!durum.uygulamaKurulu) {
                            "Open Headunit uygulaması cihazda kurulu değil."
                        } else {
                            when (durum.oturumDurumu) {
                                "connecting" -> "Bağlanıyor (${durum.aktarim})..."
                                "connected" -> "Bağlandı, video akışı bekleniyor..."
                                "failed" -> "Bağlantı başarısız. Tekrar deneyin."
                                else -> if (durum.servisBagli) "Bağlantı bekleniyor" else "Servis bağlantısı kuruluyor..."
                            }
                        }
                        Text(
                            text = durumMetni,
                            color = Color(0xFFB0BEC5),
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(20.dp))
                        if (durum.uygulamaKurulu) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { AaKontrol.kablosuzBaslat(context) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00BFA5))
                                ) {
                                    Text("Kablosuz AA Başlat", color = Color.Black, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { AaKontrol.baglanArkaPlanda(context) }
                                ) {
                                    Text("Bağlan", color = Color.White)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TextButton(onClick = { AaKontrol.uygulamaAyarlariniAc(context) }) {
                                    Text("Open Headunit Ayarları", color = Color(0xFF80CBC4))
                                }
                                TextButton(onClick = onSettings) {
                                    Text("Vela Ayarları", color = Color(0xFF90A4AE))
                                }
                            }
                        } else {
                            Button(onClick = onSettings) {
                                Text("Vela Ayarlarına Dön")
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(Color(0x9910141D), RoundedCornerShape(12.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = {
                        client.detachSurface()
                        AaKontrol.tamEkranAc(context)
                    }
                ) {
                    Text("Tam Ekran", color = Color.White, fontSize = 12.sp)
                }
                TextButton(
                    onClick = { AaKontrol.baglantiyiKes(context) }
                ) {
                    Text("Kes", color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
            }
        }
    }
}
