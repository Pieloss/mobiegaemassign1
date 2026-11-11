package com.nyp.scaffoldingapp.ui.pages

import android.text.style.BackgroundColorSpan
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyColumn

@Composable
fun HomePage(modifier: Modifier = Modifier)
{
    Column(modifier.fillMaxSize())
    {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.background(Color.Gray).fillMaxWidth())
        {
            Text("Welcome To Poopify", style = MaterialTheme.typography.headlineMedium, color = Color.Green)
            Spacer(Modifier.heightIn(12.dp))
        }

        
    }
}
