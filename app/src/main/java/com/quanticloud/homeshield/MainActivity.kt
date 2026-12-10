package com.quanticloud.homeshield

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quanticloud.homeshield.ui.PhoneTabletApp
import com.quanticloud.homeshield.ui.QcBg
import com.quanticloud.homeshield.ui.QcCard
import com.quanticloud.homeshield.ui.QcOrange
import com.quanticloud.homeshield.ui.TvDashboardApp
import com.quanticloud.homeshield.viewmodel.HubViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isTv = (resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = QcOrange,
                    onPrimary = Color.White,
                    background = QcBg,
                    surface = QcCard,
                    onSurface = Color.White
                )
            ) {
                val vm: HubViewModel = viewModel()
                val state by vm.uiState.collectAsState()
                if (isTv) {
                    TvDashboardApp(vm, state)
                } else {
                    PhoneTabletApp(vm, state)
                }
            }
        }
    }
}
