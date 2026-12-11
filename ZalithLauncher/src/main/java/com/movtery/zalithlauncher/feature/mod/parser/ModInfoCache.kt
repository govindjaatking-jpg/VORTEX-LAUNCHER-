package com.movtery.zalithlauncher.feature.mod.parser

/**
 * 模组信息数据缓存
 */
data class ModInfoCache(
    val fileHash: String,
    val modInfo: ModInfo,
    val fileName: String = "",
    val fileSize: Long = 0,
    val fileModified: Long = 0
)
