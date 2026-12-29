package cc.eu.iamcwt.img2bin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import cc.eu.iamcwt.img2bin.core.ThemeMode
import cc.eu.iamcwt.img2bin.ui.screens.BinInspectorScreen
import cc.eu.iamcwt.img2bin.ui.screens.ConverterScreen
import cc.eu.iamcwt.img2bin.ui.theme.Img2BinTheme
import cc.eu.iamcwt.img2bin.viewmodel.ConverterViewModel
import cc.eu.iamcwt.img2bin.viewmodel.InspectorViewModel

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
            var currentTab by remember { mutableIntStateOf(0) }
            val snackbarHostState = remember { SnackbarHostState() }

            val converterVm: ConverterViewModel = viewModel()
            val inspectorVm: InspectorViewModel = viewModel()
            val convState by converterVm.uiState.collectAsState()
            val inspState by inspectorVm.uiState.collectAsState()

            LaunchedEffect(convState.statusMessage, convState.errorMessage) {
                val msg = convState.errorMessage ?: convState.statusMessage
                if (msg != null) {
                    snackbarHostState.showSnackbar(msg)
                    converterVm.consumeMessages()
                }
            }

            LaunchedEffect(inspState.statusMessage, inspState.errorMessage) {
                val msg = inspState.errorMessage ?: inspState.statusMessage
                if (msg != null) {
                    snackbarHostState.showSnackbar(msg)
                    inspectorVm.consumeMessages()
                }
            }

            Img2BinTheme(themeMode = themeMode) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = if (currentTab == 0) "img2bin" else "BIN 校验",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        themeMode = when (themeMode) {
                                            ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                            ThemeMode.LIGHT -> ThemeMode.DARK
                                            ThemeMode.DARK -> ThemeMode.SYSTEM
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = when (themeMode) {
                                            ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                                        },
                                        contentDescription = "切换主题：${themeMode.label}",
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                        )
                    },
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentTab == 0,
                                onClick = { currentTab = 0 },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == 0) {
                                            Icons.Rounded.AutoFixHigh
                                        } else {
                                            Icons.Outlined.AutoFixHigh
                                        },
                                        contentDescription = "图片转换",
                                    )
                                },
                                label = { Text("转换") },
                            )
                            NavigationBarItem(
                                selected = currentTab == 1,
                                onClick = { currentTab = 1 },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == 1) {
                                            Icons.Rounded.Verified
                                        } else {
                                            Icons.Outlined.Verified
                                        },
                                        contentDescription = "BIN 校验",
                                    )
                                },
                                label = { Text("校验") },
                            )
                        }
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                ) { innerPadding ->
                    if (currentTab == 0) {
                        ConverterScreen(
                            viewModel = converterVm,
                            modifier = Modifier.padding(innerPadding),
                        )
                    } else {
                        BinInspectorScreen(
                            viewModel = inspectorVm,
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }
            }
        }
    }
}
