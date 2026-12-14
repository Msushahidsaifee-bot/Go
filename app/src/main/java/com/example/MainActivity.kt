package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.core.WebforgeAppContainer
import com.example.feature.AgentViewModel
import com.example.feature.IdeWorkspaceViewModel
import com.example.feature.WebforgeViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = WebforgeAppContainer.get(applicationContext)
        val factory = WebforgeViewModelFactory(container)
        val workspaceViewModel = ViewModelProvider(this, factory)[IdeWorkspaceViewModel::class.java]
        val agentViewModel = ViewModelProvider(this, factory)[AgentViewModel::class.java]

        setContent {
            WebforgeApp(
                container = container,
                workspaceViewModel = workspaceViewModel,
                agentViewModel = agentViewModel
            )
        }
    }
}
