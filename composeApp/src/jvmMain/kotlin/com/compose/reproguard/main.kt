package com.compose.reproguard

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Proguard ReTrace",
    ) {
        App()
    }
}