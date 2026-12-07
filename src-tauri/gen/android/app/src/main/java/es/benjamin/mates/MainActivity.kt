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

  override fun onDestroy() {
    if (ParentalBridge.activity === this) {
      ParentalBridge.activity = null
    }
    super.onDestroy()
  }
}
