package com.movtery.zalithlauncher.event.single

import com.movtery.zalithlauncher.feature.news.MinecraftNewsItem

class MinecraftNewsEvent(val items: List<MinecraftNewsItem>, val success: Boolean)
