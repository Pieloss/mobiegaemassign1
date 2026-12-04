package com.nyp.scaffoldingapp.ui.pages.playlist

import androidx.annotation.DrawableRes
import com.nyp.scaffoldingapp.R

private val covers = listOf(
    R.drawable.cover_1,
    R.drawable.cover_2,
    R.drawable.cover_3,
    R.drawable.cover_4,
    R.drawable.cover_5,
    R.drawable.cover_6,
    R.drawable.cover_7
)

@DrawableRes
fun coverFor(songId: Int): Int = covers[Math.floorMod(songId, covers.size)]