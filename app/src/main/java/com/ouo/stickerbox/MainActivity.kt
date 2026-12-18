package com.ouo.stickerbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ouo.stickerbox.ui.StickerBoxRoot
import com.ouo.stickerbox.ui.theme.StickerBoxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StickerBoxTheme {
                StickerBoxRoot()
            }
        }
    }
}
