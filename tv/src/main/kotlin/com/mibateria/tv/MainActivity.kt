package com.mibateria.tv

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mibateria.tv.ui.TvScreen
import com.mibateria.tv.ui.TvTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TvViewModel by viewModels()
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { viewModel.refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A monitor nobody touches must not fall asleep or hand the screen to the screensaver.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            TvTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                TvScreen(
                    state = state,
                    onGrantPermission = { permissions.launch(viewModel.requiredPermissions) },
                    onScan = viewModel::scan,
                    onSelect = viewModel::select,
                    onChooseAnother = viewModel::chooseAnother,
                )
            }
        }
        if (!viewModel.hasPermission()) permissions.launch(viewModel.requiredPermissions)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }
}
