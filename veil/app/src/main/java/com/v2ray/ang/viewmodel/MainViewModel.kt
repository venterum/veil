package com.v2ray.ang.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.AssetManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.v2ray.ang.AngApplication
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.dto.GroupMapItem
import com.v2ray.ang.dto.SubscriptionUpdateResult
import com.v2ray.ang.dto.TestServiceMessage
import com.v2ray.ang.dto.entities.ServersCache
import com.v2ray.ang.dto.entities.SubscriptionCache
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.extension.matchesPattern
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.extension.toastSuccess
import com.v2ray.ang.handler.AngConfigManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.MessageUtil
import com.v2ray.ang.util.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Collections
import java.util.regex.PatternSyntaxException

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private var serverList = mutableListOf<String>() // MmkvManager.decodeServerList()
    var subscriptionId: String = MmkvManager.decodeSettingsString(AppConfig.CACHE_SUBSCRIPTION_ID, "").orEmpty()
    private val _subscriptionIdFlow = MutableStateFlow(subscriptionId)
    val subscriptionIdFlow: StateFlow<String> = _subscriptionIdFlow.asStateFlow()
    var keywordFilter = ""
    val serversCache = mutableListOf<ServersCache>()
    private val _serversCacheFlow = MutableStateFlow<List<ServersCache>>(emptyList())
    val serversCacheFlow: StateFlow<List<ServersCache>> = _serversCacheFlow.asStateFlow()
    private val _isRunningFlow = MutableStateFlow(false)
    val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()
    val isRunning by lazy { MutableLiveData<Boolean>() }
    val updateListAction by lazy { MutableLiveData<Int>() }
    private val _updateListActionFlow = MutableStateFlow(0)
    val updateListActionFlow: StateFlow<Int> = _updateListActionFlow.asStateFlow()
    val updateTestResultAction by lazy { MutableLiveData<String>() }
    val netSpeed by lazy { MutableLiveData<Pair<Long, Long>>() }
    val connectionPing by lazy { MutableLiveData<String>() }
    val connectionIp by lazy { MutableLiveData<String>() }
    val connectionIpDetail by lazy { MutableLiveData<com.v2ray.ang.dto.IPAPIInfo?>() }
    val snackbarMessage by lazy { MutableLiveData<String>() }
    private var receiverRegistered = false

    /**
     * Refer to the official documentation for [registerReceiver](https://developer.android.com/reference/androidx/core/content/ContextCompat#registerReceiver(android.content.Context,android.content.BroadcastReceiver,android.content.IntentFilter,int):
     * `registerReceiver(Context, BroadcastReceiver, IntentFilter, int)`.
     *
     * The receiver is registered once per ViewModel; the activity may call this again
     * after a configuration change, in which case only the state query is re-sent.
     */
    fun startListenBroadcast() {
        if (!receiverRegistered) {
            setRunningState(false)
            val mFilter = IntentFilter(AppConfig.BROADCAST_ACTION_ACTIVITY)
            ContextCompat.registerReceiver(getApplication(), mMsgReceiver, mFilter, Utils.receiverFlags())
            receiverRegistered = true
        }
        MessageUtil.sendMsg2Service(getApplication(), AppConfig.MSG_REGISTER_CLIENT, "")
    }

    /**
     * Called when the ViewModel is cleared.
     */
    override fun onCleared() {
        if (receiverRegistered) {
            getApplication<AngApplication>().unregisterReceiver(mMsgReceiver)
            receiverRegistered = false
        }
        LogUtil.i(AppConfig.TAG, "Main ViewModel is cleared")
        super.onCleared()
    }

    /**
     * Reloads the server list based on current subscription filter.
     */
    fun reloadServerList() {
        serverList = if (subscriptionId.isEmpty()) {
            MmkvManager.decodeAllServerList()
        } else {
            MmkvManager.decodeServerList(subscriptionId)
        }

        updateCache()
        setUpdateListAction(-1)
    }

    /**
     * Removes a server by its GUID.
     * @param guid The GUID of the server to remove.
     */
    fun removeServer(guid: String) {
        serverList.remove(guid)
        MmkvManager.removeServer(guid)
        val index = getPosition(guid)
        if (index >= 0) {
            serversCache.removeAt(index)
        }
        emitServersCache()
    }

    /**
     * Swaps the positions of two servers.
     * @param fromPosition The initial position of the server.
     * @param toPosition The target position of the server.
     */
    fun swapServer(fromPosition: Int, toPosition: Int) {
        if (subscriptionId.isEmpty()) {
            swapServerInAllTab(fromPosition, toPosition)
        } else {
            Collections.swap(serverList, fromPosition, toPosition)
            Collections.swap(serversCache, fromPosition, toPosition)

            MmkvManager.encodeServerList(serverList, subscriptionId)
        }
        emitServersCache()
    }

    private fun swapServerInAllTab(fromPosition: Int, toPosition: Int) {
        if (fromPosition !in serversCache.indices || toPosition !in serversCache.indices) return
        Collections.swap(serversCache, fromPosition, toPosition)

        val newOrder = serversCache.map { it.guid }
        val grouped = linkedMapOf<String, MutableList<String>>()
        for (guid in newOrder) {
            val profile = MmkvManager.decodeServerConfig(guid) ?: continue
            val subId = profile.subscriptionId.ifEmpty { AppConfig.DEFAULT_SUBSCRIPTION_ID }
            grouped.getOrPut(subId) { mutableListOf() }.add(guid)
        }
        for ((subId, serverGuids) in grouped) {
            MmkvManager.encodeServerList(serverGuids, subId)
        }
    }

    /**
     * Updates the cache of servers.
     */
    @Synchronized
    fun updateCache() {
        serversCache.clear()
        val kw = keywordFilter.trim()
        val searchRegex = try {
            if (kw.isNotEmpty()) Regex(kw, setOf(RegexOption.IGNORE_CASE)) else null
        } catch (e: PatternSyntaxException) {
            null // Fallback to literal search if regex is invalid
        }
        for (guid in serverList) {
            val profile = MmkvManager.decodeServerConfig(guid) ?: continue
            if (kw.isEmpty()) {
                serversCache.add(ServersCache(guid, profile))
                continue
            }

            val remarks = profile.remarks
            val description = profile.description.orEmpty()
            val server = profile.server.orEmpty()
            val protocol = profile.configType.name
            if (remarks.matchesPattern(searchRegex, kw)
                || description.matchesPattern(searchRegex, kw)
                || server.matchesPattern(searchRegex, kw)
                || protocol.matchesPattern(searchRegex, kw)
            ) {
                serversCache.add(ServersCache(guid, profile))
            }
        }
        emitServersCache()
    }

    /**
     * Publishes a snapshot of [serversCache] to [serversCacheFlow] so Compose
     * consumers recompose when the list changes.
     */
    private fun emitServersCache() {
        _serversCacheFlow.value = serversCache.toList()
    }

    /**
     * Updates both the LiveData (consumed by MainActivity) and the StateFlow
     * (consumed by Compose) so both stay in sync for the running state.
     */
    private fun setRunningState(running: Boolean) {
        isRunning.value = running
        _isRunningFlow.value = running
    }

    /**
     * Updates both the LiveData and the revision flow used to signal a list refresh.
     * The StateFlow is a monotonic tick because repeated equal values would be
     * conflated and the main screen would not recompute derived group counts.
     */
    private fun setUpdateListAction(position: Int) {
        updateListAction.value = position
        _updateListActionFlow.value += 1
    }

    /**
     * Updates the configuration via subscription for all servers.
     * @return Detailed result of the subscription update operation.
     */
    fun updateConfigViaSubAll(): SubscriptionUpdateResult {
        if (subscriptionId.isEmpty()) {
            return AngConfigManager.updateConfigViaSubAll()
        } else {
            val subItem = MmkvManager.decodeSubscription(subscriptionId) ?: return SubscriptionUpdateResult()
            return AngConfigManager.updateConfigViaSub(SubscriptionCache(subscriptionId, subItem))
        }
    }

    /**
     * Exports all servers.
     * @return The number of exported servers.
     */
    fun exportAllServer(): Int {
        val serverListCopy =
            if (subscriptionId.isEmpty() && keywordFilter.isEmpty()) {
                serverList
            } else {
                serversCache.map { it.guid }.toList()
            }

        val ret = AngConfigManager.shareNonCustomConfigsToClipboard(
            getApplication<AngApplication>(),
            serverListCopy
        )
        return ret
    }

    /**
     * Tests the real ping for all servers.
     */
    fun testAllRealPing(onlyTcp: Boolean = false) {
        MessageUtil.sendMsg2TestService(
            getApplication(),
            TestServiceMessage(key = AppConfig.MSG_MEASURE_CONFIG_CANCEL)
        )
        MmkvManager.clearAllTestDelayResults(serversCache.map { it.guid }.toList())
        setUpdateListAction(-1)

        viewModelScope.launch(Dispatchers.Default) {
            if (serversCache.isEmpty()) {
                return@launch
            }
            MessageUtil.sendMsg2TestService(
                getApplication(),
                TestServiceMessage(
                    key = AppConfig.MSG_MEASURE_CONFIG_START,
                    subscriptionId = subscriptionId,
                    serverGuids = if (keywordFilter.isNotEmpty()) serversCache.map { it.guid } else emptyList(),
                    onlyTcp = onlyTcp
                )
            )
        }
    }

    fun testAllTcpPing() = testAllRealPing(onlyTcp = true)

    /**
     * Tests the real ping for one server, leaving the other results untouched.
     */
    fun testSingleRealPing(guid: String) {
        if (guid.isEmpty()) return
        viewModelScope.launch(Dispatchers.Default) {
            MessageUtil.sendMsg2TestService(
                getApplication(),
                TestServiceMessage(
                    key = AppConfig.MSG_MEASURE_CONFIG_START,
                    serverGuids = listOf(guid)
                )
            )
        }
    }

    /**
     * Tests the real ping for the current server.
     */
    fun testCurrentServerRealPing() {
        MessageUtil.sendMsg2Service(getApplication(), AppConfig.MSG_MEASURE_DELAY, "")
    }

    /**
     * Changes the subscription ID.
     * @param id The new subscription ID.
     */
    fun subscriptionIdChanged(id: String) {
        if (subscriptionId != id) {
            subscriptionId = id
            MmkvManager.encodeSettings(AppConfig.CACHE_SUBSCRIPTION_ID, subscriptionId)
        }
        _subscriptionIdFlow.value = subscriptionId
        reloadServerList()
    }

    /**
     * Gets the subscriptions.
     *
     * The "All" group is always shown when there are no subscriptions, otherwise a
     * fresh install (or a user who hid the All tab) would have no page where manually
     * added servers could appear.
     *
     * @param context The context.
     * @return The groups shown by the main pager.
     */
    fun getSubscriptions(context: Context): List<GroupMapItem> {
        val subscriptions = MmkvManager.decodeSubscriptions()
        if (subscriptionId.isNotEmpty()
            && !subscriptions.map { it.guid }.contains(subscriptionId)
        ) {
            subscriptionIdChanged("")
        }

        val groups = mutableListOf<GroupMapItem>()
        if (subscriptions.isEmpty() || MmkvManager.decodeSettingsBool(AppConfig.PREF_GROUP_ALL_DISPLAY)) {
            groups.add(
                GroupMapItem(
                    id = "",
                    remarks = context.getString(R.string.filter_config_all),
                    type = "all"
                )
            )
        }
        subscriptions.forEach { sub ->
            groups.add(
                GroupMapItem(
                    id = sub.guid,
                    remarks = sub.subscription.remarks
                )
            )
        }
        return groups
    }

    /**
     * Gets the position of a server by its GUID.
     * @param guid The GUID of the server.
     * @return The position of the server.
     */
    fun getPosition(guid: String): Int {
        serversCache.forEachIndexed { index, it ->
            if (it.guid == guid)
                return index
        }
        return -1
    }

    /**
     * Removes duplicate servers.
     * Excludes servers with complex types (Custom, PolicyGroup, or ProxyChain) from duplicate comparison.
     * @return The number of removed servers.
     */
    fun removeDuplicateServer(): Int {
        val serversCacheCopy = serversCache.toList().toMutableList()
        val deleteServer = mutableListOf<String>()

        serversCacheCopy.forEachIndexed { index, sc ->
            val profile = sc.profile
            // Skip if this profile has a complex config type
            if (profile.configType.isComplexType()) {
                return@forEachIndexed
            }

            serversCacheCopy.forEachIndexed { index2, sc2 ->
                if (index2 > index) {
                    val profile2 = sc2.profile
                    // Skip if the second profile has a complex config type
                    if (profile2.configType.isComplexType()) {
                        return@forEachIndexed
                    }

                    if (profile == profile2 && !deleteServer.contains(sc2.guid)) {
                        deleteServer.add(sc2.guid)
                    }
                }
            }
        }
        for (it in deleteServer) {
            MmkvManager.removeServer(it)
        }

        return deleteServer.count()
    }

    /**
     * Removes all servers.
     * @return The number of removed servers.
     */
    fun removeAllServer(): Int {
        val count =
            if (subscriptionId.isEmpty() && keywordFilter.isEmpty()) {
                MmkvManager.removeAllServer()
            } else {
                val serversCopy = serversCache.toList()
                for (item in serversCopy) {
                    MmkvManager.removeServer(item.guid)
                }
                serversCache.toList().count()
            }
        return count
    }

    /**
     * Removes invalid servers.
     * @return The number of removed servers.
     */
    fun removeInvalidServer(): Int {
        var count = 0
        if (subscriptionId.isEmpty() && keywordFilter.isEmpty()) {
            count += MmkvManager.removeInvalidServer("")
        } else {
            val serversCopy = serversCache.toList()
            for (item in serversCopy) {
                count += MmkvManager.removeInvalidServer(item.guid)
            }
        }
        return count
    }

    /**
     * Sorts servers by their test results.
     */
    fun sortByTestResults() {
        if (subscriptionId.isEmpty()) {
            MmkvManager.decodeSubsList().forEach { guid ->
                sortByTestResultsForSub(guid)
            }
        } else {
            sortByTestResultsForSub(subscriptionId)
        }
    }

    /**
     * Sorts servers by their test results for a specific subscription.
     * @param subId The subscription ID to sort servers for.
     */
    private fun sortByTestResultsForSub(subId: String) {
        data class ServerDelay(var guid: String, var testDelayMillis: Long)

        val serverDelays = mutableListOf<ServerDelay>()
        val serverListToSort = MmkvManager.decodeServerList(subId)

        serverListToSort.forEach { key ->
            val delay = MmkvManager.decodeServerAffiliationInfo(key)?.testDelayMillis ?: 0L
            serverDelays.add(ServerDelay(key, if (delay <= 0L) 999999 else delay))
        }
        serverDelays.sortBy { it.testDelayMillis }

        val sortedServerList = serverDelays.map { it.guid }.toMutableList()

        // Save the sorted list for this subscription
        MmkvManager.encodeServerList(sortedServerList, subId)
    }


    /**
     * Initializes assets.
     * @param assets The asset manager.
     */
    fun initAssets(assets: AssetManager) {
        viewModelScope.launch(Dispatchers.Default) {
            SettingsManager.initAssets(getApplication<AngApplication>(), assets)
        }
    }

    /**
     * Filters the configuration by a keyword.
     * @param keyword The keyword to filter by.
     */
    fun filterConfig(keyword: String) {
        if (keyword == keywordFilter) {
            return
        }
        keywordFilter = keyword
        reloadServerList()
    }

    fun findSubscriptionIdBySelect(): String? {
        // Get the selected server GUID
        val selectedGuid = MmkvManager.getSelectServer()
        if (selectedGuid.isNullOrEmpty()) {
            return null
        }

        val config = MmkvManager.decodeServerConfig(selectedGuid)
        return config?.subscriptionId
    }

    fun isAllGroupedMode(): Boolean {
        return MmkvManager.decodeSettingsBool(AppConfig.PREF_GROUP_ALL_DISPLAY, false) &&
                MmkvManager.decodeSettingsString(AppConfig.PREF_GROUP_ALL_MODE, "mode1") == "mode2"
    }

    fun isAllFreeMode(): Boolean {
        return MmkvManager.decodeSettingsBool(AppConfig.PREF_GROUP_ALL_DISPLAY, false) &&
                MmkvManager.decodeSettingsString(AppConfig.PREF_GROUP_ALL_MODE, "mode1") == "mode1"
    }

    fun shouldShowAllTabIcons(): Boolean {
        return isAllFreeMode() &&
                MmkvManager.decodeSettingsBool(AppConfig.PREF_GROUP_ALL_ICONS_VISIBLE, true)
    }

    fun onTestsFinished() {
        viewModelScope.launch(Dispatchers.Default) {
            if (MmkvManager.decodeSettingsBool(AppConfig.PREF_AUTO_REMOVE_INVALID_AFTER_TEST)) {
                removeInvalidServer()
            }

            if (MmkvManager.decodeSettingsBool(AppConfig.PREF_AUTO_SORT_AFTER_TEST)) {
                sortByTestResults()
            }

            withContext(Dispatchers.Main) {
                reloadServerList()
            }
        }
    }

    private val mMsgReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.getIntExtra("key", 0)) {
                AppConfig.MSG_STATE_RUNNING -> {
                    setRunningState(true)
                }

                AppConfig.MSG_STATE_NOT_RUNNING -> {
                    setRunningState(false)
                    netSpeed.value = 0L to 0L
                    connectionPing.value = ""
                    connectionIp.value = ""
                }

                AppConfig.MSG_STATE_START_SUCCESS -> {
                    setRunningState(true)
                }

                AppConfig.MSG_STATE_START_FAILURE -> {
                    val errorMessage = intent.getStringExtra("content")
                    snackbarMessage.value = if (!errorMessage.isNullOrBlank()) {
                        errorMessage
                    } else {
                        getApplication<AngApplication>().getString(R.string.toast_services_failure)
                    }
                    setRunningState(false)
                }

                AppConfig.MSG_STATE_STOP_SUCCESS -> {
                    setRunningState(false)
                    netSpeed.value = 0L to 0L
                    connectionPing.value = ""
                    connectionIp.value = ""
                }

                AppConfig.MSG_NET_SPEED -> {
                    val parts = intent.getStringExtra("content")?.split(";")
                    if (parts != null && parts.size == 2) {
                        val up = parts[0].toLongOrNull() ?: 0L
                        val down = parts[1].toLongOrNull() ?: 0L
                        netSpeed.value = up to down
                    }
                }

                AppConfig.MSG_MEASURE_DELAY_SUCCESS -> {
                    val content = intent.getStringExtra("content") ?: ""
                    val lines = content.split("\n")
                    val delayMatch = Regex("""(\d+)\s*(?:ms|мс)""").find(lines[0])
                    if (delayMatch != null) {
                        val millis = delayMatch.groupValues[1]
                        connectionPing.value = "${millis}ms"
                        if (lines.size >= 2) {
                            connectionIp.value = lines[1]
                        } else {
                            connectionIp.value = ""
                        }
                    } else {
                        connectionPing.value = ""
                        connectionIp.value = ""
                    }
                }

                AppConfig.MSG_MEASURE_CONFIG_SUCCESS -> {
                    val content = intent.getStringExtra("content")
                    setUpdateListAction(getPosition(content ?: ""))
                }

                AppConfig.MSG_MEASURE_CONFIG_NOTIFY -> {
                    val content = intent.getStringExtra("content")
                    updateTestResultAction.value =
                        getApplication<AngApplication>().getString(R.string.connection_runing_task_left, content)
                }

                AppConfig.MSG_MEASURE_CONFIG_FINISH -> {
                    val content = intent.getStringExtra("content")
                    if (content == "0") {
                        onTestsFinished()
                    }
                }
            }
        }
    }
}
