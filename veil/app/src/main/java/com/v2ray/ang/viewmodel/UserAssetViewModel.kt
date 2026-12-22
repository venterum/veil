package com.v2ray.ang.viewmodel

import android.app.Application
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.dto.entities.AssetUrlCache
import com.v2ray.ang.dto.entities.AssetUrlItem
import com.v2ray.ang.extension.concatUrl
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.ui.base.BaseViewModel
import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class UserAssetViewModel(application: Application) : BaseViewModel(application) {
    private val assets = mutableListOf<AssetUrlCache>()
    private val builtInGeoFiles = listOf(AppConfig.GEOSITE_DAT, AppConfig.GEOIP_DAT, AppConfig.GEOIP_ONLY_CN_PRIVATE_DAT)

    private val _assetsFlow = MutableStateFlow<List<AssetUrlCache>>(emptyList())
    val assetsFlow: StateFlow<List<AssetUrlCache>> = _assetsFlow.asStateFlow()

    private val _downloadState = MutableStateFlow(GeoDownloadState())
    val downloadState: StateFlow<GeoDownloadState> = _downloadState.asStateFlow()

    val itemCount: Int
        get() = assets.size

    fun getAssets(): List<AssetUrlCache> = assets.toList()

    fun getAsset(position: Int): AssetUrlCache? = assets.getOrNull(position)

    fun reload(geoFilesSource: String) {
        val decoded = MmkvManager.decodeAssetUrls()
        assets.clear()
        assets.addAll(buildAssetList(decoded, geoFilesSource))
        _assetsFlow.value = assets.toList()
    }

    private fun buildAssetList(
        decodedAssets: List<AssetUrlCache>?,
        geoFilesSource: String
    ): List<AssetUrlCache> {
        val savedAssets = decodedAssets ?: emptyList()
        val builtInItems = builtInGeoFiles
            .filter { geoFile -> savedAssets.none { it.assetUrl.remarks == geoFile } }
            .map {
                AssetUrlCache(
                    Utils.getUuid(),
                    AssetUrlItem(
                        it,
                        String.format(AppConfig.GITHUB_DOWNLOAD_URL, geoFilesSource).concatUrl(it),
                        locked = true
                    )
                )
            }
        // Force update URL for geoip-only-cn-private.dat
        return (builtInItems + savedAssets).map { cache ->
            if (cache.assetUrl.remarks == AppConfig.GEOIP_ONLY_CN_PRIVATE_DAT) {
                cache.copy(
                    assetUrl = cache.assetUrl.copy(
                        url = AppConfig.GEOIP_ONLY_CN_PRIVATE_URL
                    )
                )
            } else {
                cache
            }
        }
    }

    fun downloadGeoFiles(
        extDir: File,
        httpPort: Int,
        proxyUsername: String? = null,
        proxyPassword: String? = null
    ): GeoDownloadResult {
        if (_downloadState.value.isRunning) {
            return GeoDownloadResult(0, 0, emptyList())
        }

        val snapshot = getAssets()
        _downloadState.value = GeoDownloadState(isRunning = true, total = snapshot.size)

        try {
            var successCount = 0
            val failures = mutableListOf<String>()

            snapshot.forEach { cache ->
                val item = cache.assetUrl
                _downloadState.value = _downloadState.value.copy(currentFile = item.remarks)
                val portsToTry = if (httpPort == 0) listOf(0) else listOf(httpPort, 0)
                if (portsToTry.any { tryDownload(item, extDir, it, proxyUsername, proxyPassword) }) {
                    successCount++
                } else {
                    failures.add(item.remarks)
                }
                _downloadState.value = _downloadState.value.copy(
                    completed = _downloadState.value.completed + 1,
                    successCount = successCount,
                    failureCount = failures.size
                )
            }

            return GeoDownloadResult(successCount, failures.size, failures)
        } finally {
            _downloadState.value = GeoDownloadState()
        }
    }

    private fun tryDownload(
        item: AssetUrlItem,
        extDir: File,
        httpPort: Int,
        proxyUsername: String? = null,
        proxyPassword: String? = null
    ): Boolean {
        val targetTemp = File(extDir, item.remarks + "_temp")
        val target = File(extDir, item.remarks)
        try {
            if (
                HttpUtil.downloadToFile(
                    UrlContentRequest(
                        url = item.url,
                        timeout = 15000,
                        httpPort = httpPort,
                        proxyUsername = proxyUsername,
                        proxyPassword = proxyPassword
                    ),
                    targetTemp
                )
            ) {
                if (!replaceAssetFile(targetTemp, target)) {
                    LogUtil.e(AppConfig.TAG, "Failed to replace geo file: ${item.remarks}")
                    return false
                }
                return true
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to download geo file: ${item.remarks}", e)
        }
        return false
    }

    internal fun replaceAssetFile(temp: File, target: File): Boolean {
        if (!temp.renameTo(target)) {
            temp.delete()
            return false
        }
        return true
    }

    data class GeoDownloadResult(
        val successCount: Int,
        val failureCount: Int,
        val failedAssets: List<String>
    )

    data class GeoDownloadState(
        val isRunning: Boolean = false,
        val currentFile: String? = null,
        val completed: Int = 0,
        val total: Int = 0,
        val successCount: Int = 0,
        val failureCount: Int = 0
    )
}
