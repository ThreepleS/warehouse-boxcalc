package com.warehouse.boxcalc

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.warehouse.boxcalc.data.DefaultProductRepository
import com.warehouse.boxcalc.data.FileProductStorage
import com.warehouse.boxcalc.ui.main.MainScreen
import com.warehouse.boxcalc.ui.main.MainScreenViewModel
import com.warehouse.boxcalc.ui.theme.BoxCalcTheme
import com.warehouse.boxcalc.ui.theme.NothingBlack
import java.io.File

class MainActivity : ComponentActivity() {

  private val repository by lazy {
    DefaultProductRepository(
      storage = FileProductStorage(File(applicationContext.filesDir, "products.json"))
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.BLACK),
      navigationBarStyle = SystemBarStyle.dark(Color.BLACK),
    )

    setContent {
      BoxCalcTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = NothingBlack,
        ) {
          val vm: MainScreenViewModel =
            viewModel(
              factory =
                object : ViewModelProvider.Factory {
                  @Suppress("UNCHECKED_CAST")
                  override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainScreenViewModel(repository) as T
                  }
                }
            )
          MainScreen(viewModel = vm)
        }
      }
    }
  }
}
