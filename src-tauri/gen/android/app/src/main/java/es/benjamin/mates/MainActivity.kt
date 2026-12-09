package es.benjamin.mates

import android.os.Bundle
import androidx.activity.enableEdgeToEdge

class MainActivity : TauriActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    ParentalBridge.init(this)
    ParentalBridge.activity = this
  }

  /**
   * Manda la tarea a segundo plano en vez de destruir la actividad.
   *
   * El cierre por atras destruye la WebView y provoca un abort nativo
   * (FORTIFY: pthread_mutex_lock sobre un mutex destruido) que reinicia el
   * proceso y deja sin medir el tiempo durante unos segundos.
   */
  override fun onBackPressed() {
    moveTaskToBack(true)
  }

  override fun onDestroy() {
    if (ParentalBridge.activity === this) {
      ParentalBridge.activity = null
    }
    super.onDestroy()
  }
}
