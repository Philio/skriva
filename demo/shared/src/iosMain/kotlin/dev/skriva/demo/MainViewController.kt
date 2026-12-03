package dev.skriva.demo

import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController(startEmpty: Boolean) =
    ComposeUIViewController(configure = { onFocusBehavior = OnFocusBehavior.DoNothing }) { DemoApp(startEmpty = startEmpty) }
