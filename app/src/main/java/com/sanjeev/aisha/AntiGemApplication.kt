package com.sanjeev.aisha.code

import android.app.Application
import android.content.Context
import com.sanjeev.aisha.code.data.adb.AdbConnectManager
import com.sanjeev.aisha.code.data.updater.PluginUpdateCheckWorker
import com.sanjeev.aisha.code.data.updater.UpdateCheckWorker
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class AntiGemApplication : Application(), coil.ImageLoaderFactory, androidx.work.Configuration.Provider {
    /**
     * WorkManager sets itself up from this on its first use (its startup provider entry is removed in the manifest).
     * Android sometimes creates the app without running the startup providers first (seen when it started the
     * process only for the Automation accessibility service), and then the update-check scheduling in [onCreate]
     * crashed with "WorkManager is not initialized properly".
     */
    override val workManagerConfiguration: androidx.work.Configuration
        get() = androidx.work.Configuration.Builder().build()

    /**
     * Images that live on the bridge (a server's files, attachments) need the security header, which Coil's
     * default client does not send. Only requests to the bridge address get it.
     */
    override fun newImageLoader(): coil.ImageLoader {
        val client = okhttp3.OkHttpClient.Builder().proxySelector(com.sanjeev.aisha.code.data.remote.core.LocalDirectProxySelector)
            .addInterceptor { chain ->
                val req = chain.request()
                val bridge = com.sanjeev.aisha.code.data.preferences.AuthPreferences.currentBridgeHttpUrl.toHttpUrlOrNull()
                val sameServer = bridge != null && req.url.host == bridge.host && req.url.port == bridge.port
                chain.proceed(
                    if (sameServer) req.newBuilder()
                        .header(com.sanjeev.aisha.code.data.preferences.AuthPreferences.currentFramedHeader, "true")
                        .apply { com.sanjeev.aisha.code.data.preferences.AuthPreferences.edgeHeader()?.let { (n, v) -> header(n, v) } }
                        .build()
                    else req
                )
            }
            .build()
        return coil.ImageLoader.Builder(this)
            .okHttpClient(client)
            // decoded pictures kept for instant redraw: a share of the heap, not Coil's default quarter (with largeHeap
            // that quarter of the large heap could hold well over 100 MB of chat screenshots)
            .memoryCache { coil.memory.MemoryCache.Builder(this).maxSizePercent(IMAGE_MEMORY_SHARE).build() }
            .build()
    }

    /**
     * Android is short of memory, or the app went to the background: drops what can be rebuilt without the user
     * noticing. The open chat keeps its parsed messages (its list stays smooth); other chats' parsed messages go, and
     * the formatted-text / code caches shrink. Coil and the chat's web views trim themselves.
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        val keep = when {
            // in the background and Android wants memory back
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> 0.25f
            // the app's screen was just left: only other chats go (coming back must stay instant)
            level == android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> 1f
            // on screen, but the phone is running low
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> 0.5f
            else -> return
        }
        com.sanjeev.aisha.code.ui.chat.ChatFeedCache.trimToCurrent()
        // the open chat's newest part goes to disk: it shows at once if the process is ended and the chat opened again
        @Suppress("DEPRECATION")
        if (level == android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) com.sanjeev.aisha.code.ui.chat.ChatTails.onAppHidden()
        if (keep < 1f) {
            // other chats' newest parts kept in memory (their copies on disk stay)
            com.sanjeev.aisha.code.ui.chat.ChatTails.trimMemory()
            com.sanjeev.aisha.code.ui.components.CodeBlockCache.trim(keep)
            com.sanjeev.aisha.code.ui.components.MarkdownTextCache.trim(keep)
            // the theme cards' pictures: drawn again (off the main thread) when a theme picker is opened
            com.sanjeev.aisha.code.theme.trimThemeCardWallpapers()
            // the pages' shared wallpaper (Notes, Files…): drawn again (off the main thread) when one shows
            com.sanjeev.aisha.code.theme.trimPageWallpaper()
        }
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // before anything can start WebView: the folder it keeps its data in, so an old AntiGem process that is stuck
        // closing (still holding WebView's lock) can't make WebView fail to start
        com.sanjeev.aisha.code.ui.browser.WebViewDataDir.choose(this)
    }

    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    override fun onCreate() {
        // Compose 1.13 smart selection (long-press grows to the whole phone number / address / link) writes the
        // phone's suggested range into the selection unchecked: a reversed range crashed drawing the highlight
        // ("Start(69) or End(34) is out of range"). Off before any Compose code loads; plain select / copy stay.
        androidx.compose.foundation.ComposeFoundationFlags.isSmartSelectionEnabled = false
        super.onCreate()
        // a crash opens the crash screen (with the report) instead of the app just vanishing
        com.sanjeev.aisha.code.crash.CrashHandler.install(this)
        // the crash screen's own process needs none of the startup below
        if (com.sanjeev.aisha.code.crash.CrashHandler.isCrashProcess(this)) return
        // loads the saved server addresses, Remote mode and the SSH key into memory before anything connects
        com.sanjeev.aisha.code.data.preferences.AuthPreferences(this)
        // whether replies show their cost (Settings → Appearance), from the prefs file just read
        com.sanjeev.aisha.code.data.preferences.ReplyCostSetting.init(this)
        // jump-to-bottom button position, opacity, idle fade and gap above the input box
        com.sanjeev.aisha.code.data.preferences.JumpButtonSetting.init(this)
        // how the app talks to the Antigravity hub: gRPC, or its WebSocket once gRPC is gone (saved mode, default AUTO)
        com.sanjeev.aisha.code.data.remote.core.hubws.HubTransport.init(this)
        // where chat pictures that arrive as data are kept as files (its trim runs in the background)
        com.sanjeev.aisha.code.data.media.InlineMediaStore.init(this)
        // the chosen light / dark themes and the custom ones, before the first screen draws
        com.sanjeev.aisha.code.theme.ThemeManager.init(this)
        // the chat wallpaper choice (the user's picture, if any, loads in the background)
        com.sanjeev.aisha.code.theme.ChatWallpaper.init(this)
        // the terminal: the app theme's colors or Termux's own black look (Settings → Terminal)
        com.sanjeev.aisha.code.theme.ThemeTerminal.init(this)
        // picture pets (pet packs): the list loads in the background; power state for their still frames
        com.sanjeev.aisha.code.ui.components.pet.pack.PetPacks.init(this)
        com.sanjeev.aisha.code.ui.components.pet.pack.PetStore.init(this)
        com.sanjeev.aisha.code.ui.components.pet.pack.PackPower.start(this)
        // the app language (Settings → Language), from its cache, before the first screen draws
        com.sanjeev.aisha.code.i18n.LanguageManager.init(this)
        UpdateCheckWorker.schedule(this)
        PluginUpdateCheckWorker.schedule(this)
        // mini app reminders and exact-time tasks: alarms again (Android may have dropped them), off the main thread
        com.sanjeev.aisha.code.data.miniapps.MiniAppScheduler.rearmAsync(this)
        Thread { com.sanjeev.aisha.code.ui.miniapps.MiniAppShortcuts.migrate(this) }.start()
        // Reconnects adb when Wireless debugging turns back on (it gets a new port every time)
        AdbConnectManager.init(this)
        // ADB / Shizuku / root: which one Android Automation uses, and Shizuku's binder listeners
        com.sanjeev.aisha.code.data.adb.DeviceAccess.init(this)
        // the rooted Ubuntu chroot runtime: its installs and which one is in use (no root call here)
        com.sanjeev.aisha.code.data.local.chroot.ChrootManager.init(this)
        // the normal APK installed over the chroot one: back to AntiGem's environment (the chroot can't run here)
        com.sanjeev.aisha.code.data.local.chroot.ChrootManager.leaveIfNotInThisBuild(this)
        com.sanjeev.aisha.code.data.ssh.SshSessionFactory.init(this)
        // Connect to PC: the paired PCs and the one in use (AuthPreferences reads the latter on its own too)
        com.sanjeev.aisha.code.data.pc.PcConnect.init(this)
        // the cloud project new Antigravity chats start in (Remote Agents), before the first chat is created
        com.sanjeev.aisha.code.data.agent.agy.AgyCloud.init(this)
    }
}

/** Share of the app's memory class Coil may use for decoded images (its default is 0.25). */
private const val IMAGE_MEMORY_SHARE = 0.15
