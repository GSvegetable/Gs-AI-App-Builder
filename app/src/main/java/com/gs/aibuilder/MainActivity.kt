package com.gs.aibuilder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.gs.aibuilder.ui.StudioRoot
import com.gs.aibuilder.ui.theme.ClaudeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ClaudeTheme {
                StudioRoot()
            }
        }
    }
}
