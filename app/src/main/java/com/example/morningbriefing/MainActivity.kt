package com.example.morningbriefing

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.morningbriefing.presentation.navigation.MorningBriefingRoot
import com.example.morningbriefing.ui.theme.MorningBriefingTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MorningBriefingTheme {
                MorningBriefingRoot()
            }
        }
    }
}
