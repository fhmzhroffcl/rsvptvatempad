package com.tempadrsvp.eink

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.FileObserver
import com.tempadrsvp.eink.cover.BookIdentityReader
import com.tempadrsvp.eink.cover.CoverCache
import com.tempadrsvp.eink.cover.CoverStamp
import com.tempadrsvp.eink.cover.CoverStyle
import com.tempadrsvp.eink.eink.EinkController
import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.parse.BookDocument
import com.tempadrsvp.eink.parse.BookLoader
import com.tempadrsvp.eink.parse.SampleText
import com.tempadrsvp.eink.parse.ContentsIndex
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.parse.TocEntry
import com.tempadrsvp.eink.persist.Bookmark
import com.tempadrsvp.eink.persist.AppSettings
import com.tempadrsvp.eink.persist.PrefsStore
import com.tempadrsvp.eink.persist.ReadingProgress
import com.tempadrsvp.eink.persist.ReadingStore
import com.tempadrsvp.eink.persist.RecentFile
import com.tempadrsvp.eink.rsvp.Chunker
import com.tempadrsvp.eink.rsvp.Pages
import com.tempadrsvp.eink.rsvp.ProgressMap
import com.tempadrsvp.eink.rsvp.RsvpOptions
import com.tempadrsvp.eink.rsvp.Scrub
import com.tempadrsvp.eink.rsvp.TimelinePruner
import com.tempadrsvp.eink.rsvp.Timing
import com.tempadrsvp.eink.rsvp.TokenizedBook
import com.tempadrsvp.eink.rsvp.Tokenizer
import com.tempadrsvp.eink.storage.BookScanner
import com.tempadrsvp.eink.storage.ShelfBook
import com.tempadrsvp.eink.storage.StorageAccess
import com.tempadrsvp.eink.tva.ObGuidebook
import com.tempadrsvp.eink.ui.BookShelfView
import com.tempadrsvp.eink.ui.BookmarksView
import com.tempadrsvp.eink.ui.ChaptersView
import com.tempadrsvp.eink.ui.FlashOverlayView
import com.tempadrsvp.eink.ui.FolderBrowserView
import com.tempadrsvp.eink.ui.HalftoneView
import com.tempadrsvp.eink.ui.ImportModalView
import com.tempadrsvp.eink.ui.LoadingOverlayView
import com.tempadrsvp.eink.ui.HomeHeaderView
import com.tempadrsvp.eink.ui.HudHeaderView
import com.tempadrsvp.eink.ui.MenuBarView
import com.tempadrsvp.eink.ui.OnboardingView
import com.tempadrsvp.eink.ui.Palette
import com.tempadrsvp.eink.ui.ReaderIconBar
import com.tempadrsvp.eink.ui.RsvpViewportView
import com.tempadrsvp.eink.ui.SacredTimelineView
import com.tempadrsvp.eink.ui.SettingsPanel
import com.tempadrsvp.eink.ui.ShelfPagerBar
import com.tempadrsvp.eink.ui.SplashView
import com.tempadrsvp.eink.ui.ShelfItem
import com.tempadrsvp.eink.ui.Telemetry
import com.tempadrsvp.eink.ui.TemPadFrameLayout
import com.tempadrsvp.eink.ui.TvaSimView
import java.io.File
import java.util.concurrent.Executors

class MainActivity : Activity(), RsvpViewportView.Listener {

    private enum class Screen { SPLASH, ONBOARD, HOME, READER, BROWSE, TVA, IMPORT, BOOKMARKS, CHAPTERS }

    private lateinit var store: ReadingStore
    private lateinit var root: TemPadFrameLayout
    private lateinit var homeColumn: LinearLayout
    private lateinit var readerColumn: LinearLayout
    private lateinit var homeHeader: HomeHeaderView
    private lateinit var homeTimeline: SacredTimelineView
    private lateinit var swipePrompt: TextView
    private lateinit var coverProgress: TextView
    private lateinit var grantBtn: Button
    private lateinit var shelf: BookShelfView
    private lateinit var pager: ShelfPagerBar
    private lateinit var homeMenu: MenuBarView
    private lateinit var splash: SplashView
    private lateinit var onboarding: OnboardingView
    private lateinit var tvaSim: TvaSimView
    private lateinit var importModal: ImportModalView
    private lateinit var loadingOverlay: LoadingOverlayView
    private lateinit var overlayHost: FrameLayout
    private lateinit var header: HudHeaderView
    private lateinit var halftone: HalftoneView
    private lateinit var viewport: RsvpViewportView
    private lateinit var preview: TextView
    private lateinit var timeline: SacredTimelineView
    private lateinit var flash: FlashOverlayView
    private lateinit var controls: LinearLayout
    private lateinit var browser: FolderBrowserView
    private lateinit var readerBar: ReaderIconBar
    private var bookmarkIndex: Int = -1
    private lateinit var settingsPanel: SettingsPanel
    private lateinit var bookmarksView: BookmarksView
    private lateinit var chaptersView: ChaptersView
    private var contents: List<TocEntry> = emptyList()
    private var archiveBook: ShelfBook? = null
    private var shelfConfirmLong = false
    private var pendingPanel: String? = null
    private var readerKeyLong = false

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val eink = EinkController()
    private val coverMem = HashMap<String, Bitmap>()
    private lateinit var coverStore: CoverCache
    private var booksObserver: FileObserver? = null
    private var coverPass = 0

    private var settings = AppSettings()
    private var book: BookDocument = SampleText.document
    private var tokenized: TokenizedBook = Tokenizer.tokenize(SampleText.document.chapters)
    private var wordIndex: Int = 0
    private var playing: Boolean = false
    private var wordsSinceClear: Int = 0
    private var wordsIntoPlay: Int = 0
    private var settingsOpen: Boolean = false
    private var scrubbing: Boolean = false
    private var lastScrubWord: Int = -1
    private var loading: Boolean = false
    private var screen: Screen = Screen.SPLASH
    private var pendingLaunch: Intent? = null
    private var splashDone: Boolean = false
    private var library: List<ShelfBook> = emptyList()
    private var browseDir: File = StorageAccess.defaultBooksDir()
    private var storageDialog: AlertDialog? = null
    private var hadStoragePermission: Boolean = false

    private val tick = object : Runnable {
        override fun run() {
            if (!playing) return
            advancePlayback()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        store = ReadingStore(PrefsStore(this))
        settings = store.loadSettings()
        coverStore = CoverCache(this)
        L10n.set(settings.language)
        eink.enabled = settings.rockchipFastEpd
        pendingLaunch = intent
        buildUi()
        applyPalette()
        showSplash()
        hadStoragePermission = StorageAccess.hasPermission(this)
        refreshLibrary()
        eink.apply(root, EinkController.Mode.FULL)
        handler.postDelayed({ finishSplash() }, SPLASH_MS)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!splashDone) {
            pendingLaunch = intent
            return
        }
        handleLaunchIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        val granted = StorageAccess.hasPermission(this)
        if (granted) {
            storageDialog?.dismiss()
            storageDialog = null
        }
        if (granted && !hadStoragePermission) {
            // Returned from All Files Access: scan Books immediately.
            refreshLibrary()
        } else if (screen == Screen.HOME || screen == Screen.BROWSE) {
            refreshLibrary()
        }
        watchBooksFolder()
        hadStoragePermission = granted
        if (screen == Screen.BROWSE) browser.directory = browseDir
        if (screen == Screen.ONBOARD) onboarding.refreshStorage()
        if (screen == Screen.TVA) tvaSim.resumeTicks()
        updateGrantButton()
    }

    override fun onPause() {
        super.onPause()
        pausePlayback()
        persistProgress()
        persistSettings()
        booksObserver?.stopWatching()
        if (::tvaSim.isInitialized) tvaSim.pauseTicks()
    }

    override fun onDestroy() {
        booksObserver?.stopWatching()
        handler.removeCallbacksAndMessages(null)
        io.shutdownNow()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (settingsOpen) {
            closeSettings()
            return
        }
        when (screen) {
            Screen.BOOKMARKS -> closeBookmarks()
            Screen.CHAPTERS -> closeChapters()
            Screen.TVA -> if (!tvaSim.handleBack()) showHome()
            Screen.READER, Screen.BROWSE, Screen.IMPORT -> showHome()
            Screen.ONBOARD, Screen.SPLASH -> { }
            Screen.HOME -> super.onBackPressed()
        }
    }

    private fun buildUi() {
        val frame = TemPadFrameLayout(this)
        root = frame

        homeColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }
        homeHeader = HomeHeaderView(this).apply {
            langListener = HomeHeaderView.LangListener { toggleLanguage() }
        }
        homeTimeline = SacredTimelineView(this).apply { compact = true }
        swipePrompt = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dp(6), dp(2), dp(6), dp(2))
        }
        coverProgress = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            visibility = View.GONE
        }
        grantBtn = Button(this).apply {
            text = L10n.grantStorage()
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            isAllCaps = true
            stateListAnimator = null
            elevation = 0f
            minHeight = 0
            minimumHeight = 0
            setPadding(dp(8), dp(4), dp(8), dp(4))
            setOnClickListener { requestStorageAccess() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(30)
            )
        }
        shelf = BookShelfView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            listener = object : BookShelfView.Listener {
                override fun onOpen(book: ShelfBook) = openShelfBook(book)
                override fun onPage(delta: Int) {
                    refreshPager()
                    eink.apply(this@MainActivity.shelf, EinkController.Mode.FULL)
                }
                override fun onBookMenu(book: ShelfBook) = showArchiveBookMenu(book)
            }
        }
        pager = ShelfPagerBar(this).apply {
            listener = ShelfPagerBar.Listener { delta ->
                shelf.pageBy(delta)
                refreshPager()
                eink.apply(shelf, EinkController.Mode.FULL)
            }
        }
        homeMenu = MenuBarView(this).apply {
            listener = MenuBarView.Listener { item -> onHomeMenu(item) }
        }
        homeColumn.addView(homeHeader)
        homeColumn.addView(homeTimeline)
        homeColumn.addView(swipePrompt)
        homeColumn.addView(coverProgress)
        homeColumn.addView(grantBtn)
        homeColumn.addView(shelf)
        pager.root.visibility = View.GONE
        homeColumn.addView(pager.root)
        homeColumn.addView(homeMenu)

        readerColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }
        header = HudHeaderView(this).apply {
            langListener = HudHeaderView.LangListener { toggleLanguage() }
        }
        halftone = HalftoneView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(6)
            )
        }
        viewport = RsvpViewportView(this).apply {
            listener = this@MainActivity
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        preview = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 2
            setPadding(dp(8), dp(2), dp(8), dp(2))
        }
        controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(1), 0, dp(1))
        }
        readerBar = ReaderIconBar(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            listener = object : ReaderIconBar.Listener {
                override fun onAction(id: String) = onReaderAction(id)
                override fun onLongAction(id: String) {
                    when (id) {
                        "MARK" -> openBookmarks()
                        "CHAPTER" -> openChapters()
                    }
                }
            }
        }
        controls.addView(readerBar)
        timeline = SacredTimelineView(this).apply {
            scrubEnabled = true
            isClickable = true
            scrubListener = object : SacredTimelineView.ScrubListener {
                override fun onScrubStart() = beginTimelineScrub()
                override fun onScrub(ratio: Float) = previewTimelineScrub(ratio)
                override fun onScrubEnd(ratio: Float) = finishTimelineScrub(ratio)
            }
        }

        readerColumn.addView(header)
        readerColumn.addView(halftone)
        readerColumn.addView(viewport)
        readerColumn.addView(preview)
        readerColumn.addView(controls)
        readerColumn.addView(timeline)

        browser = FolderBrowserView(this).apply {
            visibility = View.GONE
            listener = object : FolderBrowserView.Listener {
                override fun onOpenBook(file: File) = openPath(file)
                override fun onEnterDir(dir: File) {
                    browseDir = dir
                    browser.directory = dir
                    eink.apply(browser, EinkController.Mode.FULL)
                }
                override fun onUp() {
                    val parent = browseDir.parentFile
                    val rootFs = StorageAccess.primaryStorage()
                    browseDir = when {
                        parent == null -> rootFs
                        browseDir.absolutePath == rootFs.absolutePath -> rootFs
                        parent.absolutePath.startsWith("/storage") -> parent
                        else -> rootFs
                    }
                    browser.directory = browseDir
                    eink.apply(browser, EinkController.Mode.FULL)
                }
                override fun onSetFolder() {
                    settings = settings.copy(booksFolder = browseDir.absolutePath)
                    persistSettings()
                    Toast.makeText(this@MainActivity, L10n.booksFolderSet(), Toast.LENGTH_SHORT).show()
                    refreshLibrary()
                }
                override fun onSafFallback() = launchPicker()
                override fun onClose() = showHome()
            }
        }

        overlayHost = FrameLayout(this)
        overlayHost.addView(
            homeColumn,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        overlayHost.addView(
            readerColumn,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        overlayHost.addView(
            browser,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        flash = FlashOverlayView(this)
        overlayHost.addView(
            flash,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        settingsPanel = SettingsPanel(this)
        settingsPanel.bind(object : SettingsPanel.Host {
            override fun currentSettings(): AppSettings = settings
            override fun applySettings(next: AppSettings) = applySettingsFromPanel(next)
            override fun booksFolderLabel(): String = booksFolder().absolutePath
            override fun onGrantStorage() = requestStorageAccess()
            override fun onCloseSettings() = closeSettings()
            override fun onRunOnboarding() = replayOnboarding()
            override fun onToggleLanguage() = toggleLanguage()
            override fun onRegenerateCovers() = regenerateCovers()
            override fun onExportCovers() = exportCovers()
        })
        overlayHost.addView(
            settingsPanel.root,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        splash = SplashView(this)
        splash.onStep = {
            val mode = if (splash.isSettled()) EinkController.Mode.FULL else EinkController.Mode.PARTIAL
            eink.apply(splash, mode)
        }
        overlayHost.addView(
            splash,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        onboarding = OnboardingView(this)
        onboarding.bind(object : OnboardingView.Host {
            override fun currentSettings(): AppSettings = settings
            override fun applySettings(next: AppSettings) = applySettingsFromPanel(next)
            override fun storageGranted(): Boolean = StorageAccess.hasPermission(this@MainActivity)
            override fun onGrantStorage() = requestStorageAccess()
            override fun onFinished() = finishOnboarding()
            override fun onBootComplete() {
                eink.apply(root, EinkController.Mode.FULL)
            }
        })
        overlayHost.addView(
            onboarding.root,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        tvaSim = TvaSimView(this)
        tvaSim.bind(object : TvaSimView.Host {
            override fun onCloseSim() = showHome()
            override fun onOpenGuidebookRsvp() {
                applyBook(ObGuidebook.document(), persistRecent = false)
            }
            override fun onOpenCaseRsvp(document: com.tempadrsvp.eink.parse.BookDocument) {
                applyBook(document, persistRecent = false)
            }
            override fun onSimChanged() {
                eink.apply(tvaSim.root, EinkController.Mode.FULL)
            }
        })
        overlayHost.addView(
            tvaSim.root,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        bookmarksView = BookmarksView(this).apply {
            visibility = View.GONE
            host = object : BookmarksView.Host {
                override fun onJump(mark: Bookmark) = jumpToBookmark(mark)
                override fun onRename(mark: Bookmark) = renameBookmark(mark)
                override fun onDelete(mark: Bookmark) = deleteBookmark(mark)
                override fun onCloseBookmarks() = closeBookmarks()
            }
        }
        chaptersView = ChaptersView(this).apply {
            visibility = View.GONE
            host = object : ChaptersView.Host {
                override fun onJumpChapter(entry: TocEntry) = jumpToChapter(entry)
                override fun onPrevChapter() = jumpChapter(-1)
                override fun onNextChapter() = jumpChapter(1)
                override fun onCloseChapters() = closeChapters()
            }
        }
        overlayHost.addView(
            bookmarksView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        overlayHost.addView(
            chaptersView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        importModal = ImportModalView(this)
        importModal.bind(object : ImportModalView.Host {
            override fun onBrowseFolders() = showBrowser()
            override fun onPasteText() {
                importModal.hide()
                showPasteDialog()
            }
            override fun onCloseImport() = showHome()
        })
        overlayHost.addView(
            importModal.root,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        loadingOverlay = LoadingOverlayView(this).apply {
            visibility = View.GONE
            onStep = { eink.apply(this, EinkController.Mode.PARTIAL) }
        }
        overlayHost.addView(
            loadingOverlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        frame.addView(
            overlayHost,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        setContentView(frame)
        viewport.overScrollMode = View.OVER_SCROLL_NEVER
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val data = intent?.data
        if (data != null) {
            openUri(data)
            return
        }
        showHome()
    }

    private fun hideAllScreens() {
        homeColumn.visibility = View.GONE
        readerColumn.visibility = View.GONE
        browser.visibility = View.GONE
        splash.visibility = View.GONE
        onboarding.hide()
        tvaSim.hide()
        importModal.hide()
        loadingOverlay.visibility = View.GONE
        if (::bookmarksView.isInitialized) bookmarksView.visibility = View.GONE
        if (::chaptersView.isInitialized) chaptersView.visibility = View.GONE
    }

    private fun showSplash() {
        screen = Screen.SPLASH
        hideAllScreens()
        splash.visibility = View.VISIBLE
        splash.palette = Palette.of(settings.darkMode)
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun finishSplash() {
        if (splashDone) return
        splashDone = true
        val launch = pendingLaunch
        pendingLaunch = null
        if (launch?.data != null) {
            handleLaunchIntent(launch)
            return
        }
        if (!settings.onboardingCompleted) {
            showOnboarding()
        } else {
            showHome()
        }
    }

    private fun showOnboarding() {
        closeSettings(refresh = false)
        screen = Screen.ONBOARD
        hideAllScreens()
        onboarding.show(Palette.of(settings.darkMode))
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun finishOnboarding() {
        settings = settings.copy(onboardingCompleted = true, storagePromptShown = true)
        persistSettings()
        showHome()
        refreshLibrary()
    }

    private fun replayOnboarding() {
        closeSettings(refresh = false)
        settings = settings.copy(onboardingCompleted = false)
        persistSettings()
        showOnboarding()
    }

    private fun showTva() {
        pausePlayback()
        closeSettings(refresh = false)
        screen = Screen.TVA
        hideAllScreens()
        tvaSim.state.reducedMotion = settings.reducedMotion
        tvaSim.incursionFreq = com.tempadrsvp.eink.tva.IncursionScheduler.parse(settings.incursionFreq)
        tvaSim.state.restorePrunes(settings.prunedEarthIds.split(',').filter { it.isNotBlank() })
        tvaSim.state.pruneListener = { ids ->
            settings = settings.copy(prunedEarthIds = ids.joinToString(","))
            persistSettings()
        }
        tvaSim.show(Palette.of(settings.darkMode))
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun showImport() {
        pausePlayback()
        closeSettings(refresh = false)
        screen = Screen.IMPORT
        hideAllScreens()
        homeColumn.visibility = View.VISIBLE
        importModal.show(Palette.of(settings.darkMode))
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun showHome() {
        pausePlayback()
        persistProgress()
        closeSettings(refresh = false)
        screen = Screen.HOME
        hideAllScreens()
        homeColumn.visibility = View.VISIBLE
        refreshHomeChrome()
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun showReader() {
        closeSettings(refresh = false)
        screen = Screen.READER
        hideAllScreens()
        readerColumn.visibility = View.VISIBLE
        refreshChrome()
        renderWord()
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun showBrowser() {
        pausePlayback()
        closeSettings(refresh = false)
        screen = Screen.BROWSE
        hideAllScreens()
        if (!StorageAccess.hasPermission(this)) {
            requestStorageAccess()
        }
        val preferred = booksFolder()
        browseDir = when {
            preferred.exists() -> preferred
            StorageAccess.primaryStorage().exists() -> StorageAccess.primaryStorage()
            else -> preferred
        }
        browser.directory = browseDir
        homeColumn.visibility = View.GONE
        readerColumn.visibility = View.GONE
        browser.visibility = View.VISIBLE
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun booksFolder(): File {
        val saved = settings.booksFolder
        return if (saved.isNotBlank()) File(saved) else StorageAccess.ensureBooksDir()
    }

    private fun maybePromptStorage() {
        if (StorageAccess.hasPermission(this)) return
        if (settings.storagePromptShown && library.size > 1) return
        settings = settings.copy(storagePromptShown = true)
        persistSettings()
        showStoragePrompt()
    }

    private fun showStoragePrompt() {
        if (StorageAccess.hasPermission(this)) return
        storageDialog?.dismiss()
        val message = TextView(this).apply {
            text = "ALLOW STORAGE ACCESS TO SCAN /Books"
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(16), dp(16), dp(8))
            setTextColor(if (settings.darkMode) Color.WHITE else Color.BLACK)
            setBackgroundColor(if (settings.darkMode) Color.BLACK else Color.WHITE)
        }
        val dialog = AlertDialog.Builder(this, R.style.Theme_TemPad_Dialog)
            .setTitle("TVA STORAGE")
            .setView(message)
            .setPositiveButton("[ALLOW STORAGE]") { _, _ -> requestStorageAccess() }
            .setNegativeButton("[LATER]", null)
            .create()
        dialog.setOnDismissListener { storageDialog = null }
        dialog.window?.setWindowAnimations(0)
        storageDialog = dialog
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(if (settings.darkMode) Color.WHITE else Color.BLACK)
        }
    }

    private fun requestStorageAccess() {
        StorageAccess.request(this)
    }

    private fun updateGrantButton() {
        grantBtn.visibility = if (StorageAccess.hasPermission(this)) View.GONE else View.VISIBLE
    }

    private fun shelfFrame(): Pair<Int, Int> {
        val viewH = if (shelf.height > 0) shelf.height else 480
        return shelf.coverPixelSize(viewH)
    }

    private fun refreshLibrary() {
        updateGrantButton()
        val folder = booksFolder()
        val (frameW, frameH) = shelfFrame()
        if (splashDone && screen == Screen.HOME) {
            loadingOverlay.palette = Palette.of(settings.darkMode)
            loadingOverlay.bindArchive()
        }
        io.execute {
            val scanned = try {
                BookScanner.scanLibrary(folder)
            } catch (_: Exception) {
                emptyList()
            }
            val sample = ShelfBook(
                path = SampleText.ID,
                title = SampleText.TITLE,
                format = "SAMPLE",
                sourceType = SourceType.SAMPLE,
                sizeBytes = 0,
                modified = 0
            )
            val all = listOf(sample) + scanned
            coverStore.sweep(all)
            val style = CoverStyle.parse(settings.coverStyle)
            val wifi = onWifi()
            val pass = ++coverPass
            val items = ArrayList<ShelfItem>()
            all.forEachIndexed { index, shelfBook ->
                val memKey = shelfBook.path + ":" + shelfBook.modified + ":" + style.name
                val cover = coverMem[memKey]
                    ?: coverStore.loadCached(shelfBook, style, frameW, frameH)
                    ?: coverStore.generate(shelfBook, style, stampFor(shelfBook), wifi, frameW = frameW, frameH = frameH).also {
                        coverMem[memKey] = it
                    }
                coverMem[memKey] = cover
                val author = try {
                    BookIdentityReader.read(shelfBook).author
                } catch (_: Exception) {
                    ""
                }
                items.add(ShelfItem(shelfBook, cover, progressLabelFor(shelfBook), author))
                handler.post {
                    if (pass != coverPass) return@post
                    coverProgress.visibility = View.VISIBLE
                    coverProgress.text = "PROCESSING CASE FILES ${index + 1}/${all.size}"
                    shelf.items = items.toList()
                }
            }
            handler.post {
                if (pass != coverPass) return@post
                library = all
                shelf.items = items
                homeHeader.bind(folder.absolutePath, all.size)
                coverProgress.visibility = View.GONE
                if (scanned.isEmpty() && !StorageAccess.hasPermission(this@MainActivity)) {
                    maybePromptStorage()
                }
                refreshHomeChrome()
                refreshPager()
                loadingOverlay.visibility = View.GONE
                if (screen == Screen.HOME) eink.apply(root, EinkController.Mode.FULL)
                retryPendingCovers(all, style)
            }
        }
    }

    private fun stampFor(book: ShelfBook): CoverStamp {
        val progress = store.loadProgress(book.path) ?: return CoverStamp.NEW
        val pct = if (progress.wordCount > 0) Pages.percent(progress.wordIndex, progress.wordCount) else 0
        return when {
            pct >= 99 -> CoverStamp.FINISHED
            pct > 0 -> CoverStamp.READING
            else -> CoverStamp.NEW
        }
    }

    private fun onWifi(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun retryPendingCovers(books: List<ShelfBook>, style: CoverStyle) {
        if (!onWifi()) {
            handler.postDelayed({ if (screen == Screen.HOME) refreshLibrary() }, 30_000L)
            return
        }
        io.execute {
            books.forEach { book ->
                val meta = coverStore.readMeta(book)
                if (meta?.pendingOnline == true && !coverStore.keepOriginal(book)) {
                    val (frameW, frameH) = shelfFrame()
                    val bmp = coverStore.generate(book, style, stampFor(book), wifi = true, frameW = frameW, frameH = frameH)
                    coverMem[book.path + ":" + book.modified + ":" + style.name] = bmp
                }
            }
            handler.post {
                if (screen == Screen.HOME) {
                    shelf.items = library.map {
                        ShelfItem(
                            it,
                            coverMem[it.path + ":" + it.modified + ":" + style.name],
                            progressLabelFor(it),
                            try { BookIdentityReader.read(it).author } catch (_: Exception) { "" }
                        )
                    }
                }
            }
        }
    }

    private fun watchBooksFolder() {
        booksObserver?.stopWatching()
        val folder = booksFolder()
        if (!folder.exists()) return
        booksObserver = object : FileObserver(folder.absolutePath, CREATE or DELETE or MOVED_FROM or MOVED_TO or CLOSE_WRITE) {
            override fun onEvent(event: Int, path: String?) {
                handler.post { refreshLibrary() }
            }
        }
        booksObserver?.startWatching()
    }

    private fun regenerateCovers() {
        coverMem.clear()
        coverStore.clearAll()
        refreshLibrary()
    }

    private fun exportCovers() {
        val style = CoverStyle.parse(settings.coverStyle)
        val dest = File(booksFolder(), ".tempad-covers")
        io.execute {
            val (frameW, frameH) = shelfFrame()
            library.forEach { coverStore.export(it, style, dest, frameW, frameH) }
            handler.post {
                Toast.makeText(this, "COVERS EXPORTED", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun findAnotherCover(book: ShelfBook) {
        val style = CoverStyle.parse(settings.coverStyle)
        val next = (coverStore.readMeta(book)?.candidateIndex ?: 0) + 1
        io.execute {
            coverStore.setKeepOriginal(book, false)
            val (frameW, frameH) = shelfFrame()
            val bmp = coverStore.generate(book, style, stampFor(book), onWifi(), candidateIndex = next, keepOriginal = false, frameW = frameW, frameH = frameH)
            coverMem[book.path + ":" + book.modified + ":" + style.name] = bmp
            handler.post { refreshLibrary() }
        }
    }

    private fun useEmbeddedCover(book: ShelfBook) {
        val style = CoverStyle.parse(settings.coverStyle)
        io.execute {
            coverStore.setKeepOriginal(book, false)
            val (frameW, frameH) = shelfFrame()
            val bmp = coverStore.generate(book, style, stampFor(book), wifi = false, forceEmbedded = true, keepOriginal = false, frameW = frameW, frameH = frameH)
            coverMem[book.path + ":" + book.modified + ":" + style.name] = bmp
            handler.post { refreshLibrary() }
        }
    }

    private fun keepOriginalCover(book: ShelfBook) {
        val style = CoverStyle.parse(settings.coverStyle)
        io.execute {
            coverStore.setKeepOriginal(book, true)
            val (frameW, frameH) = shelfFrame()
            val bmp = coverStore.generate(book, style, stampFor(book), wifi = false, keepOriginal = true, frameW = frameW, frameH = frameH)
            coverMem[book.path + ":" + book.modified + ":" + style.name] = bmp
            handler.post { refreshLibrary() }
        }
    }

    private fun progressLabelFor(book: ShelfBook): String {
        val id = book.path
        val p = store.loadProgress(id) ?: return L10n.newLabel()
        val words = p.wordCount
        if (words <= 0) return "P${p.chapterIndex + 1}"
        val pct = Pages.percent(p.wordIndex, words)
        val pages = Pages.pageCount(words, p.pageCount)
        val page = Pages.currentPage(p.wordIndex, words, p.pageCount)
        return "$pct%  P$page/$pages"
    }

    private fun refreshHomeChrome() {
        val lastId = settings.lastBookId
        val lastTitle = settings.lastBookTitle.ifBlank {
            library.firstOrNull { it.path == lastId }?.title.orEmpty()
        }
        swipePrompt.visibility = View.VISIBLE
        val promptTitle = if (com.tempadrsvp.eink.text.Cjk.contains(lastTitle)) lastTitle else lastTitle.uppercase()
        swipePrompt.typeface = if (com.tempadrsvp.eink.text.Cjk.contains(lastTitle)) {
            com.tempadrsvp.eink.text.CjkFonts.typeface() ?: Typeface.MONOSPACE
        } else {
            Typeface.MONOSPACE
        }
        swipePrompt.text = if (lastTitle.isNotBlank()) {
            "${L10n.tapCover()}  ·  ${promptTitle.take(28)}"
        } else {
            L10n.tapCover()
        }
        shelf.emptyMessage = L10n.noBooks()
        grantBtn.text = L10n.grantStorage()
        val progress = if (lastId.isNotBlank()) store.loadProgress(lastId) else null
        val words = progress?.wordCount ?: 0
        val idx = progress?.wordIndex ?: 0
        val pages = Pages.pageCount(words.coerceAtLeast(1), progress?.pageCount ?: 0)
        val page = Pages.currentPage(idx, words.coerceAtLeast(1), progress?.pageCount ?: 0)
        val pct = if (words > 0) Pages.percent(idx, words) else 0
        homeTimeline.bind(
            wordIndex = idx,
            wordCount = words.coerceAtLeast(1),
            chapterStarts = intArrayOf(0),
            etaLabel = if (lastTitle.isNotBlank()) lastTitle.uppercase().take(18) else L10n.archive(),
            chapterLabel = lastTitle.uppercase().take(24),
            status = L10n.sacredTimeline(),
            pageLabel = L10n.pruneLabel(page, pages, (pages - page).coerceAtLeast(0)),
            percentLabel = "$pct%",
            currentPage = page,
            pageCount = pages
        )
        val palette = Palette.of(settings.darkMode)
        swipePrompt.setTextColor(palette.fg)
        swipePrompt.setBackgroundColor(palette.bg)
        refreshPager()
    }

    private fun refreshPager() {
        if (!::pager.isInitialized) return
        pager.bind(shelf.page, shelf.lastPage(), Palette.of(settings.darkMode))
    }

    private fun onHomeMenu(item: String) {
        when (item) {
            "TVA" -> showTva()
            "ARCHIVE" -> {
                shelf.page = 0
                refreshLibrary()
            }
            "IMPORT" -> showImport()
            "RESUME" -> resumeLastBook()
            "SET" -> openSettings()
        }
    }

    private fun resumeLastBook() {
        val last = settings.lastBookId
        if (last.isBlank()) {
            Toast.makeText(this, L10n.noLastBook(), Toast.LENGTH_SHORT).show()
            return
        }
        when {
            last == SampleText.ID -> applyBook(BookLoader.loadSample(), persistRecent = false)
            last == ObGuidebook.ID_EN || last == ObGuidebook.ID_BM ->
                applyBook(ObGuidebook.document(last == ObGuidebook.ID_BM), persistRecent = false)
            last.startsWith("paste:") -> {
                val pasted = store.loadPasteText()
                if (pasted.isNotBlank()) applyBook(BookLoader.loadPaste(pasted), persistRecent = false)
            }
            last.startsWith("content:") -> openUri(Uri.parse(last))
            File(last).isFile -> openPath(File(last))
            else -> {
                val recent = store.loadRecents().firstOrNull { it.id == last }
                if (recent != null && File(recent.uri).isFile) openPath(File(recent.uri))
                else Toast.makeText(this, L10n.lastBookMissing(), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openShelfBook(shelfBook: ShelfBook) {
        val cover = coverMem[shelfBook.path + ":" + shelfBook.modified]
        showBookLoading(shelfBook.title, shelfBook.format, cover, 0)
        if (shelfBook.path == SampleText.ID) {
            handler.post {
                showBookLoading(shelfBook.title, shelfBook.format, cover, 2)
                applyBook(BookLoader.loadSample(), persistRecent = false)
            }
            return
        }
        openPath(File(shelfBook.path), shelfBook.title, shelfBook.format, cover)
    }

    private fun showBookLoading(title: String, format: String, cover: android.graphics.Bitmap?, step: Int) {
        loading = true
        loadingOverlay.palette = Palette.of(settings.darkMode)
        loadingOverlay.bindBook(title, format, cover, step)
        eink.apply(loadingOverlay, EinkController.Mode.FULL)
    }

    private fun openPath(
        file: File,
        title: String = file.nameWithoutExtension,
        format: String = file.extension.uppercase().ifBlank { "TXT" },
        cover: android.graphics.Bitmap? = coverMem[file.absolutePath + ":" + file.lastModified()]
    ) {
        showBookLoading(title, format, cover, 0)
        io.execute {
            handler.post { showBookLoading(title, format, cover, 1) }
            try {
                val doc = BookLoader.loadFile(file)
                handler.post {
                    showBookLoading(doc.title, format, cover, 2)
                    loading = false
                    loadingOverlay.visibility = View.GONE
                    applyBook(doc, persistRecent = true)
                }
            } catch (_: Exception) {
                handler.post {
                    loading = false
                    loadingOverlay.visibility = View.GONE
                    Toast.makeText(this, L10n.unableToRead(), Toast.LENGTH_SHORT).show()
                    if (screen == Screen.HOME) refreshHomeChrome()
                }
            }
        }
    }

    private fun applyBook(document: BookDocument, persistRecent: Boolean) {
        pausePlayback()
        book = document
        tokenized = Tokenizer.tokenize(document.chapters)
        val saved = store.loadProgress(document.id)
        wordIndex = if (saved == null) 0 else ProgressMap.restore(
            document.chapters,
            tokenized,
            saved.wordIndex,
            saved.wordCount,
            saved.tokenizer
        )
        remapBookmarks(document)
        bookmarkIndex = store.loadBookmark(document.id)
        contents = ContentsIndex.resolve(document, tokenized)
        if (saved != null) {
            settings = settings.copy(wpm = saved.wpm)
        }
        settings = settings.copy(lastBookId = document.id, lastBookTitle = document.title)
        if (persistRecent && document.sourceType != SourceType.SAMPLE) {
            store.addRecent(
                RecentFile(document.id, document.title, document.sourcePath ?: document.id, document.sourceType.name)
            )
        }
        persistSettings()
        persistProgress()
        showReader()
        when (pendingPanel) {
            "bookmarks" -> openBookmarks()
            "chapters" -> openChapters()
        }
        pendingPanel = null
    }

    private fun openUri(uri: Uri) {
        loading = true
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
        }
        io.execute {
            try {
                val doc = BookLoader.loadUri(this, uri)
                handler.post {
                    loading = false
                    applyBook(doc, persistRecent = true)
                }
            } catch (_: Exception) {
                handler.post {
                    loading = false
                    loadingOverlay.visibility = View.GONE
                    Toast.makeText(this, L10n.unableToRead(), Toast.LENGTH_SHORT).show()
                    showHome()
                }
            }
        }
    }

    private fun renderWord() {
        viewport.rsvpMode = settings.rsvpMode
        viewport.focalStyle = settings.focalStyle
        viewport.anchorPct = settings.anchorPct
        viewport.fontFamily = settings.fontFamily
        viewport.emptyHint = L10n.tapCenter()
        viewport.holdLabel = L10n.hold()
        viewport.applyTypeface()
        viewport.fontPx = fontPx()
        if (tokenized.wordCount == 0) {
            viewport.showWord("", 0, playing)
            eink.apply(viewport, EinkController.Mode.PARTIAL)
            return
        }
        val chunk = Chunker.chunkAt(tokenized.tokens, wordIndex, settings.chunkMode)
        val prev = tokenized.tokens.getOrNull(chunk.startWordIndex - 1)?.text.orEmpty()
        val next = tokenized.tokens.getOrNull(chunk.endWordIndex + 1)?.text.orEmpty()
        viewport.showWord(chunk.display, chunk.focalIndex, playing, prev, next)
        if (playing || scrubbing) {
            eink.apply(viewport, EinkController.Mode.PARTIAL)
        }
    }

    private fun refreshChrome() {
        val palette = Palette.of(settings.darkMode)
        val chapterTitle = currentChapterName()
        val status = when {
            loading -> L10n.loading()
            playing -> L10n.playing()
            else -> L10n.standby()
        }
        header.bind(
            title = L10n.orgFull(),
            subtitle = (book.title + "  //  " + chapterTitle).uppercase().take(42),
            telemetry = Telemetry.statusLine(playing, settings.wpm, wordIndex, settings.darkMode)
        )
        val pages = Pages.pageCount(tokenized.wordCount, book.pageCount)
        val page = Pages.currentPage(wordIndex, tokenized.wordCount, book.pageCount)
        val pct = Pages.percent(wordIndex, tokenized.wordCount)
        timeline.bind(
            wordIndex = wordIndex,
            wordCount = tokenized.wordCount,
            chapterStarts = tokenized.chapterStarts,
            etaLabel = etaLabel(),
            chapterLabel = chapterTitle.uppercase().take(28),
            status = "$status  //  ${settings.wpm} WPM",
            pageLabel = TimelinePruner.pruneLabel(page, pages),
            percentLabel = "$pct%",
            currentPage = page,
            pageCount = pages
        )
        if (playing && !scrubbing) {
            preview.visibility = View.GONE
        } else {
            preview.visibility = View.VISIBLE
            preview.text = if (tokenized.wordCount == 0) {
                L10n.noText()
            } else {
                Tokenizer.contextSentence(tokenized.tokens, wordIndex)
            }
        }
        readerBar.wpm = settings.wpm
        readerBar.modeBadge = RsvpOptions.badge(settings.rsvpMode, settings.chunkMode)
        readerBar.playing = playing
        readerBar.bookmarked = bookmarkIndex >= 0
        readerBar.invalidate()
        preview.setTextColor(palette.fg)
        preview.setBackgroundColor(palette.bg)
    }

    private fun applyPalette() {
        val palette = Palette.of(settings.darkMode)
        root.palette = palette
        homeHeader.palette = palette
        homeTimeline.palette = palette
        shelf.palette = palette
        homeMenu.palette = palette
        splash.palette = palette
        loadingOverlay.palette = palette
        header.palette = palette
        readerBar.palette = palette
        halftone.palette = palette
        viewport.palette = palette
        timeline.palette = palette
        browser.palette = palette
        preview.setTextColor(palette.fg)
        preview.setBackgroundColor(palette.bg)
        swipePrompt.setTextColor(palette.fg)
        swipePrompt.setBackgroundColor(palette.bg)
        styleButton(grantBtn, palette)
        eink.enabled = settings.rockchipFastEpd
        if (settingsOpen) settingsPanel.show(palette)
        if (screen == Screen.ONBOARD) onboarding.show(Palette.of(settings.darkMode), reset = false)
        if (screen == Screen.TVA) tvaSim.show(palette)
        if (screen == Screen.IMPORT) importModal.show(palette)
        refreshPager()
        for (i in 0 until controls.childCount) {
            val child = controls.getChildAt(i)
            if (child is Button) styleButton(child, palette)
        }
        window.decorView.setBackgroundColor(palette.bg)
        when (screen) {
            Screen.READER -> {
                refreshChrome()
                renderWord()
            }
            Screen.HOME, Screen.IMPORT -> refreshHomeChrome()
            Screen.TVA -> tvaSim.rebuild()
            Screen.ONBOARD -> onboarding.rebuild()
            Screen.SPLASH -> splash.invalidate()
            Screen.BROWSE -> browser.invalidate()
            Screen.BOOKMARKS -> {
                bookmarksView.palette = palette
                bookmarksView.invalidate()
            }
            Screen.CHAPTERS -> {
                chaptersView.palette = palette
                chaptersView.invalidate()
            }
        }
    }

    private fun styleButton(btn: Button, palette: Palette) {
        btn.setTextColor(palette.bg)
        btn.setBackgroundColor(palette.fg)
        btn.background = android.graphics.drawable.ColorDrawable(palette.fg)
    }

    private fun fontPx(): Float {
        val sp = when (settings.fontStep.coerceIn(0, 5)) {
            0 -> 22f
            1 -> 26f
            2 -> 32f
            3 -> 38f
            4 -> 44f
            else -> 52f
        }
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
    }

    private fun playPlayback() {
        if (screen != Screen.READER) return
        if (tokenized.wordCount == 0) return
        if (scrubbing) return
        if (wordIndex >= tokenized.wordCount) wordIndex = 0
        applyRewindOnResume()
        wordsIntoPlay = 0
        playing = true
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        refreshChrome()
        renderWord()
        scheduleNext()
    }

    private fun pausePlayback() {
        val wasPlaying = playing
        playing = false
        handler.removeCallbacks(tick)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        persistProgress()
        if (screen == Screen.READER && wasPlaying) {
            refreshChrome()
            renderWord()
            eink.apply(timeline, EinkController.Mode.FULL)
        }
    }

    private fun togglePlay() {
        if (playing) pausePlayback() else playPlayback()
    }

    private fun scheduleNext() {
        if (!playing || tokenized.wordCount == 0) return
        val chunk = Chunker.chunkAt(tokenized.tokens, wordIndex, settings.chunkMode)
        val wpm = Timing.warmupWpm(settings.wpm, wordsIntoPlay, settings.warmupRamp)
        val delay = Timing.delayMs(
            token = chunk.display,
            wpm = wpm,
            paragraphEnd = chunk.paragraphEnd,
            chunkWords = chunk.wordCount,
            pauseWeight = settings.pauseWeight
        )
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, delay)
    }

    private fun advancePlayback() {
        if (!playing) return
        val next = Chunker.nextIndex(tokenized.tokens, wordIndex, settings.chunkMode)
        wordsSinceClear++
        wordsIntoPlay++
        val prevPage = Pages.currentPage(wordIndex, tokenized.wordCount, book.pageCount)
        if (next >= tokenized.wordCount) {
            wordIndex = (tokenized.wordCount - 1).coerceAtLeast(0)
            persistProgress()
            pausePlayback()
            return
        }
        wordIndex = next
        persistProgress()
        renderWord()
        val newPage = Pages.currentPage(wordIndex, tokenized.wordCount, book.pageCount)
        if (newPage != prevPage) {
            val pages = Pages.pageCount(tokenized.wordCount, book.pageCount)
            val pct = Pages.percent(wordIndex, tokenized.wordCount)
            val chapterTitle = currentChapterName()
            timeline.bind(
                wordIndex = wordIndex,
                wordCount = tokenized.wordCount,
                chapterStarts = tokenized.chapterStarts,
                etaLabel = etaLabel(),
                chapterLabel = chapterTitle.uppercase().take(28),
                status = "PLAYING  //  ${settings.wpm} WPM",
                pageLabel = TimelinePruner.pruneLabel(newPage, pages),
                percentLabel = "$pct%",
                currentPage = newPage,
                pageCount = pages
            )
            eink.apply(timeline, EinkController.Mode.PARTIAL)
        }
        if (settings.autoClearEvery > 0 && wordsSinceClear >= settings.autoClearEvery) {
            wordsSinceClear = 0
            ghostClear(resumeAfter = true)
            return
        }
        scheduleNext()
    }

    private fun jumpBySetting(direction: Int) {
        when (settings.jumpSize) {
            RsvpOptions.JUMP_WORDS -> jumpWords(direction)
            RsvpOptions.JUMP_PARAGRAPH -> jumpParagraph(direction)
            else -> jumpSentence(direction)
        }
    }

    private fun jumpWords(direction: Int) {
        if (screen != Screen.READER || tokenized.wordCount == 0) return
        wordIndex = (wordIndex + direction * 10).coerceIn(0, tokenized.wordCount - 1)
        afterJump()
    }

    private fun jumpParagraph(direction: Int) {
        if (screen != Screen.READER || tokenized.wordCount == 0) return
        val last = tokenized.wordCount - 1
        if (direction > 0) {
            var i = wordIndex
            while (i < last && !tokenized.tokens[i].paragraphEnd) i++
            wordIndex = (i + 1).coerceAtMost(last)
        } else {
            var start = wordIndex
            while (start > 0 && !tokenized.tokens[start - 1].paragraphEnd) start--
            wordIndex = if (wordIndex > start) {
                start
            } else {
                var prev = (start - 1).coerceAtLeast(0)
                while (prev > 0 && !tokenized.tokens[prev - 1].paragraphEnd) prev--
                prev
            }
        }
        afterJump()
    }

    private fun jumpSentence(direction: Int) {
        if (screen != Screen.READER || tokenized.wordCount == 0) return
        val currentSentence = tokenized.sentenceIndexForWord(wordIndex)
        val targetSentence = (currentSentence + direction).coerceIn(0, tokenized.sentenceStarts.lastIndex)
        wordIndex = if (direction < 0 && tokenized.tokens[wordIndex].sentenceIndex == currentSentence) {
            val start = tokenized.sentenceStart(currentSentence)
            if (wordIndex > start) start else tokenized.sentenceStart((currentSentence - 1).coerceAtLeast(0))
        } else {
            tokenized.sentenceStart(targetSentence)
        }
        afterJump()
    }

    private fun afterJump() {
        persistProgress()
        if (playing) {
            renderWord()
            scheduleNext()
        } else {
            refreshChrome()
            renderWord()
            eink.apply(root, EinkController.Mode.PARTIAL)
        }
    }

    private fun bumpWpm(delta: Int) {
        settings = settings.copy(wpm = Timing.clampWpm(settings.wpm + delta))
        persistSettings()
        if (!playing) refreshChrome() else readerBar.wpm = settings.wpm
        if (settingsOpen) settingsPanel.rebuild()
    }

    private fun cycleModeFromBadge() {
        settings = settings.copy(rsvpMode = RsvpOptions.cycle(settings.rsvpMode, 4))
        persistSettings()
        refreshChrome()
        renderWord()
        eink.apply(viewport, EinkController.Mode.PARTIAL)
    }

    private fun applyRewindOnResume() {
        if (wordIndex <= 0 || tokenized.wordCount == 0) return
        wordIndex = when (settings.rewindOnResume) {
            RsvpOptions.REWIND_3 -> (wordIndex - 3).coerceAtLeast(0)
            RsvpOptions.REWIND_5 -> (wordIndex - 5).coerceAtLeast(0)
            RsvpOptions.REWIND_SENTENCE -> tokenized.sentenceStart(tokenized.sentenceIndexForWord(wordIndex))
            else -> wordIndex
        }
    }

    private fun beginTimelineScrub() {
        if (screen != Screen.READER || tokenized.wordCount == 0) return
        scrubbing = true
        lastScrubWord = -1
        if (playing) {
            playing = false
            handler.removeCallbacks(tick)
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        preview.visibility = View.VISIBLE
        readerBar.playing = false
    }

    private fun previewTimelineScrub(ratio: Float) {
        if (screen != Screen.READER || tokenized.wordCount == 0) return
        val idx = Scrub.wordIndex(ratio, tokenized.wordCount)
        if (idx == lastScrubWord) return
        lastScrubWord = idx
        wordIndex = idx
        refreshChrome()
        renderWord()
        eink.apply(timeline, EinkController.Mode.PARTIAL)
    }

    private fun finishTimelineScrub(ratio: Float) {
        if (screen != Screen.READER || tokenized.wordCount == 0) {
            scrubbing = false
            return
        }
        wordIndex = Scrub.wordIndex(ratio, tokenized.wordCount)
        lastScrubWord = wordIndex
        scrubbing = false
        persistProgress()
        refreshChrome()
        renderWord()
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun ghostClear(resumeAfter: Boolean = false) {
        val wasPlaying = playing
        handler.removeCallbacks(tick)
        eink.apply(root, EinkController.Mode.FULL)
        flash.flashColor = if (settings.darkMode) Color.WHITE else Color.BLACK
        flash.visibility = View.VISIBLE
        flash.invalidate()
        handler.postDelayed({
            flash.flashColor = if (settings.darkMode) Color.BLACK else Color.WHITE
            flash.invalidate()
            handler.postDelayed({
                flash.visibility = View.GONE
                root.invalidate()
                header.invalidate()
                viewport.invalidate()
                timeline.invalidate()
                eink.apply(root, EinkController.Mode.FULL)
                if (resumeAfter && wasPlaying) {
                    playing = true
                    scheduleNext()
                }
            }, 40)
        }, 80)
    }

    private fun persistProgress() {
        if (tokenized.wordCount == 0) return
        if (book.sourceType == SourceType.SAMPLE && screen == Screen.HOME && settings.lastBookId != SampleText.ID) {
            return
        }
        store.saveProgress(
            ReadingProgress(
                bookId = book.id,
                wordIndex = wordIndex,
                chapterIndex = tokenized.chapterIndexForWord(wordIndex),
                wpm = settings.wpm,
                wordCount = tokenized.wordCount,
                pageCount = book.pageCount,
                tokenizer = ProgressMap.TOKENIZER
            )
        )
    }

    private fun persistSettings() {
        store.saveSettings(
            settings.copy(
                lastBookId = settings.lastBookId.ifBlank { book.id },
                lastBookTitle = settings.lastBookTitle.ifBlank { book.title },
                wpm = settings.wpm
            )
        )
    }

    private fun etaLabel(): String {
        val remaining = (tokenized.wordCount - wordIndex).coerceAtLeast(0)
        val ms = remaining * Timing.baseDelayMs(settings.wpm)
        val totalSec = (ms / 1000L).toInt()
        val m = totalSec / 60
        val s = totalSec % 60
        return "ETA %d:%02d".format(m, s)
    }

    override fun onCenterTap() = togglePlay()
    override fun onLeftTap() = jumpBySetting(-1)
    override fun onRightTap() = jumpBySetting(1)

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (settings.keyDebug && com.tempadrsvp.eink.input.KeyMap.side(keyCode) == com.tempadrsvp.eink.input.KeyMap.Side.NONE) {
            android.widget.Toast.makeText(this, "KEY $keyCode", android.widget.Toast.LENGTH_SHORT).show()
        }
        when (com.tempadrsvp.eink.input.KeyMap.side(keyCode)) {
            com.tempadrsvp.eink.input.KeyMap.Side.LEFT -> return handleVolumeKey(up = true, event = event)
            com.tempadrsvp.eink.input.KeyMap.Side.RIGHT -> return handleVolumeKey(up = false, event = event)
            com.tempadrsvp.eink.input.KeyMap.Side.CONFIRM -> {
                if (screen == Screen.HOME && !settingsOpen) {
                    if (event?.repeatCount == 0) {
                        shelfConfirmLong = false
                        event.startTracking()
                    }
                    return true
                }
                if (screen == Screen.READER) togglePlay()
                if (screen == Screen.BOOKMARKS) bookmarksView.confirm()
                if (screen == Screen.CHAPTERS) chaptersView.confirm()
                if (screen == Screen.TVA) tvaSim.handleConfirm()
                return true
            }
            com.tempadrsvp.eink.input.KeyMap.Side.BACK -> {
                if (settingsOpen) {
                    closeSettings()
                    return true
                }
                if (screen == Screen.ONBOARD || screen == Screen.SPLASH) return true
                if (screen == Screen.BOOKMARKS) {
                    closeBookmarks()
                    return true
                }
                if (screen == Screen.CHAPTERS) {
                    closeChapters()
                    return true
                }
                if (screen == Screen.TVA && tvaSim.handleBack()) return true
                if (screen != Screen.HOME) {
                    showHome()
                    return true
                }
            }
            com.tempadrsvp.eink.input.KeyMap.Side.NONE -> {
                if (keyCode == KeyEvent.KEYCODE_BOOKMARK || keyCode == KeyEvent.KEYCODE_MENU) {
                    if (screen == Screen.READER) {
                        openBookmarks()
                        return true
                    }
                    if (screen == Screen.HOME) {
                        shelf.openMenu()
                        return true
                    }
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == StorageAccess.REQ_READ) {
            refreshLibrary()
        }
    }

    private fun showPasteDialog() {
        pausePlayback()
        val input = EditText(this).apply {
            typeface = Typeface.MONOSPACE
            hint = L10n.pasteHint()
            setText(store.loadPasteText())
            minLines = 6
            gravity = Gravity.TOP
            setTextColor(if (settings.darkMode) Color.WHITE else Color.BLACK)
            setBackgroundColor(if (settings.darkMode) Color.BLACK else Color.WHITE)
        }
        val dialog = AlertDialog.Builder(this, R.style.Theme_TemPad_Dialog)
            .setTitle(L10n.pasteText())
            .setView(input)
            .setPositiveButton(L10n.read()) { _, _ ->
                val text = input.text?.toString().orEmpty()
                if (text.isNotBlank()) {
                    store.savePasteText(text)
                    applyBook(BookLoader.loadPaste(text), persistRecent = true)
                }
            }
            .setNegativeButton(L10n.cancel(), null)
            .create()
        dialog.window?.setWindowAnimations(0)
        dialog.show()
    }

    private fun launchPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "text/plain",
                    "text/*",
                    "application/epub+zip",
                    "application/pdf",
                    "application/octet-stream"
                )
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivityForResult(intent, REQ_OPEN)
        } catch (_: Exception) {
            Toast.makeText(this, L10n.pickerUnavailable(), Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_OPEN && resultCode == RESULT_OK) {
            data?.data?.let { openUri(it) }
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        val up = com.tempadrsvp.eink.input.KeyMap.isPrevious(keyCode)
        val down = com.tempadrsvp.eink.input.KeyMap.isNext(keyCode)
        if ((up || down) && screen == Screen.READER && !settingsOpen && !readerKeyLong) {
            handleReaderKey(up)
            return true
        }
        if (up || down) return true
        if (com.tempadrsvp.eink.input.KeyMap.side(keyCode) == com.tempadrsvp.eink.input.KeyMap.Side.CONFIRM &&
            screen == Screen.HOME && !settingsOpen
        ) {
            if (!shelfConfirmLong) shelf.confirm()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        if (screen == Screen.READER && com.tempadrsvp.eink.input.KeyMap.isNext(keyCode)) {
            readerKeyLong = true
            openBookmarks()
            return true
        }
        if (screen == Screen.READER && com.tempadrsvp.eink.input.KeyMap.isPrevious(keyCode)) {
            readerKeyLong = true
            openChapters()
            return true
        }
        if (screen == Screen.HOME &&
            com.tempadrsvp.eink.input.KeyMap.side(keyCode) == com.tempadrsvp.eink.input.KeyMap.Side.CONFIRM
        ) {
            shelfConfirmLong = true
            shelf.openMenu()
            return true
        }
        return super.onKeyLongPress(keyCode, event)
    }

    private fun handleVolumeKey(up: Boolean, event: KeyEvent?): Boolean {
        val repeat = event?.repeatCount ?: 0
        if (repeat == 0) {
            readerKeyLong = false
            event?.startTracking()
        }
        if (screen == Screen.READER && !settingsOpen) {
            // Short press jumps on key up. A hold opens bookmarks or chapters.
            return true
        }
        handleReaderKey(up)
        return true
    }

    private fun handleReaderKey(up: Boolean) {
        when {
            settingsOpen -> bumpWpm(if (up) settings.wpmStep else -settings.wpmStep)
            screen == Screen.TVA -> tvaSim.handleKey(up)
            screen == Screen.BOOKMARKS -> {
                bookmarksView.step(if (up) -1 else 1)
                eink.apply(bookmarksView, EinkController.Mode.FULL)
            }
            screen == Screen.CHAPTERS -> {
                chaptersView.step(if (up) -1 else 1)
                eink.apply(chaptersView, EinkController.Mode.FULL)
            }
            screen == Screen.READER -> when (settings.volKeyMode) {
                RsvpOptions.KEYS_WPM -> bumpWpm(if (up) settings.wpmStep else -settings.wpmStep)
                RsvpOptions.KEYS_PLAY -> if (up) playPlayback() else pausePlayback()
                else -> jumpBySetting(if (up) -1 else 1)
            }
            screen == Screen.HOME -> {
                shelf.step(if (up) -1 else 1)
                refreshPager()
                eink.apply(shelf, EinkController.Mode.FULL)
            }
        }
    }

    private fun openSettings() {
        pausePlayback()
        settingsOpen = true
        settingsPanel.show(Palette.of(settings.darkMode))
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun closeSettings(refresh: Boolean = true) {
        if (!settingsOpen && settingsPanel.root.visibility != View.VISIBLE) return
        settingsOpen = false
        settingsPanel.hide()
        if (refresh) {
            applyPalette()
            eink.apply(root, EinkController.Mode.FULL)
        }
    }

    private fun applySettingsFromPanel(next: AppSettings) {
        val previousStyle = settings.coverStyle
        settings = next.copy(
            wpm = Timing.clampWpm(next.wpm),
            chunkMode = RsvpOptions.clampChunk(next.chunkMode),
            chunkSize = if (next.chunkMode == RsvpOptions.CHUNK_PHRASE) 1 else next.chunkMode.coerceIn(1, 4),
            fontStep = next.fontStep.coerceIn(0, 5)
        )
        eink.enabled = settings.rockchipFastEpd
        if (previousStyle != settings.coverStyle) {
            coverMem.clear()
            coverStore.clearAll()
            refreshLibrary()
        }
        tvaSim.state.reducedMotion = settings.reducedMotion
        tvaSim.incursionFreq = com.tempadrsvp.eink.tva.IncursionScheduler.parse(settings.incursionFreq)
        L10n.set(settings.language)
        persistSettings()
        applyPalette()
        if (screen == Screen.ONBOARD) onboarding.rebuild()
        if (screen == Screen.READER) {
            refreshChrome()
            renderWord()
        }
    }

    private fun onReaderAction(id: String) {
        when (id) {
            "ARCHIVE" -> showHome()
            "PLAY" -> togglePlay()
            "SLOWER" -> bumpWpm(-settings.wpmStep)
            "WPM" -> bumpWpm(settings.wpmStep)
            "FASTER" -> bumpWpm(settings.wpmStep)
            "BACK" -> jumpWordBack()
            "CHAPTER" -> openChapters()
            "MARK" -> saveBookmarkHere()
            "MODE" -> cycleModeFromBadge()
            "CLR" -> ghostClear()
            "SET" -> openSettings()
        }
    }

    private fun jumpWordBack() {
        if (screen != Screen.READER || tokenized.wordCount == 0) return
        wordIndex = (wordIndex - 1).coerceAtLeast(0)
        afterJump()
    }

    private fun currentChapterName(): String {
        if (contents.isEmpty()) {
            val chapter = tokenized.chapterIndexForWord(wordIndex)
            return book.chapters.getOrNull(chapter)?.title ?: book.title
        }
        val index = ContentsIndex.currentIndex(contents, wordIndex)
        return contents.getOrNull(index)?.title ?: book.title
    }

    private fun jumpChapter(direction: Int) {
        if (tokenized.wordCount == 0 || contents.isEmpty()) return
        val current = ContentsIndex.currentIndex(contents, wordIndex)
        val target = (current + direction).coerceIn(0, contents.lastIndex)
        wordIndex = contents[target].wordIndex.coerceIn(0, (tokenized.wordCount - 1).coerceAtLeast(0))
        if (screen == Screen.CHAPTERS) {
            chaptersView.bind(contents, target, book.title)
        }
        afterJump()
        if (screen == Screen.CHAPTERS) showReader()
    }

    private fun saveBookmarkHere() {
        if (screen != Screen.READER || tokenized.wordCount == 0) return
        val snippet = Tokenizer.contextSentence(tokenized.tokens, wordIndex).replace('\n', ' ').take(72)
        val mark = Bookmark(
            id = "bm-${book.id.hashCode()}-${wordIndex}-${System.currentTimeMillis()}",
            bookId = book.id,
            wordIndex = wordIndex,
            chapterName = currentChapterName(),
            percent = Pages.percent(wordIndex, tokenized.wordCount),
            snippet = snippet,
            timestamp = System.currentTimeMillis(),
            label = "",
            tokenizer = ProgressMap.TOKENIZER
        )
        store.addBookmark(mark)
        bookmarkIndex = wordIndex
        readerBar.bookmarked = true
        Toast.makeText(this, L10n.bookmarkSaved(), Toast.LENGTH_SHORT).show()
        eink.apply(readerBar, EinkController.Mode.PARTIAL)
    }

    private fun openBookmarks() {
        pausePlayback()
        screen = Screen.BOOKMARKS
        bookmarksView.palette = Palette.of(settings.darkMode)
        bookmarksView.bookTitle = book.title
        bookmarksView.marks = store.loadBookmarks(book.id)
        bookmarksView.visibility = View.VISIBLE
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun closeBookmarks() {
        bookmarksView.visibility = View.GONE
        showReader()
    }

    private fun remapBookmarks(document: BookDocument) {
        val marks = store.loadBookmarks(document.id)
        if (marks.isEmpty()) return
        var changed = false
        marks.forEach { mark ->
            if (mark.tokenizer == ProgressMap.TOKENIZER) return@forEach
            val mapped = ProgressMap.restore(
                document.chapters,
                tokenized,
                mark.wordIndex,
                0,
                mark.tokenizer
            )
            store.deleteBookmark(document.id, mark.id)
            store.addBookmark(mark.copy(wordIndex = mapped, tokenizer = ProgressMap.TOKENIZER))
            changed = true
        }
        if (changed) bookmarkIndex = store.loadBookmark(document.id)
    }

    private fun jumpToBookmark(mark: Bookmark) {
        wordIndex = mark.wordIndex.coerceIn(0, (tokenized.wordCount - 1).coerceAtLeast(0))
        bookmarksView.visibility = View.GONE
        showReader()
        afterJump()
    }

    private fun deleteBookmark(mark: Bookmark) {
        store.deleteBookmark(book.id, mark.id)
        bookmarksView.marks = store.loadBookmarks(book.id)
        bookmarkIndex = store.loadBookmark(book.id)
        readerBar.bookmarked = bookmarkIndex >= 0
        eink.apply(bookmarksView, EinkController.Mode.FULL)
    }

    private fun renameBookmark(mark: Bookmark) {
        val input = EditText(this).apply {
            typeface = Typeface.MONOSPACE
            setText(mark.displayLabel())
            setTextColor(if (settings.darkMode) Color.WHITE else Color.BLACK)
            setBackgroundColor(if (settings.darkMode) Color.BLACK else Color.WHITE)
        }
        val dialog = AlertDialog.Builder(this, R.style.Theme_TemPad_Dialog)
            .setTitle(L10n.rename())
            .setView(input)
            .setPositiveButton(L10n.rename()) { _, _ ->
                store.renameBookmark(book.id, mark.id, input.text?.toString().orEmpty())
                bookmarksView.marks = store.loadBookmarks(book.id)
                eink.apply(bookmarksView, EinkController.Mode.FULL)
            }
            .setNegativeButton(L10n.cancel(), null)
            .create()
        dialog.window?.setWindowAnimations(0)
        dialog.show()
    }

    private fun openChapters() {
        pausePlayback()
        if (contents.isEmpty()) contents = ContentsIndex.resolve(book, tokenized)
        screen = Screen.CHAPTERS
        chaptersView.palette = Palette.of(settings.darkMode)
        chaptersView.bind(contents, ContentsIndex.currentIndex(contents, wordIndex), book.title)
        chaptersView.visibility = View.VISIBLE
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun closeChapters() {
        chaptersView.visibility = View.GONE
        showReader()
    }

    private fun jumpToChapter(entry: TocEntry) {
        wordIndex = entry.wordIndex.coerceIn(0, (tokenized.wordCount - 1).coerceAtLeast(0))
        chaptersView.visibility = View.GONE
        showReader()
        afterJump()
    }

    private fun showArchiveBookMenu(shelfBook: ShelfBook) {
        archiveBook = shelfBook
        val labels = arrayOf(
            L10n.read(),
            L10n.bookmarks(),
            L10n.chapters(),
            "FIND ANOTHER COVER",
            "USE EMBEDDED",
            "KEEP ORIGINAL COVER"
        )
        val dialog = AlertDialog.Builder(this, R.style.Theme_TemPad_Dialog)
            .setTitle(shelfBook.title)
            .setItems(labels) { _, which ->
                when (which) {
                    0 -> openShelfBook(shelfBook)
                    1 -> openShelfBookThen(shelfBook, bookmarks = true)
                    2 -> openShelfBookThen(shelfBook, bookmarks = false)
                    3 -> findAnotherCover(shelfBook)
                    4 -> useEmbeddedCover(shelfBook)
                    else -> keepOriginalCover(shelfBook)
                }
            }
            .setNegativeButton(L10n.cancel(), null)
            .create()
        dialog.window?.setWindowAnimations(0)
        dialog.show()
    }

    private fun openShelfBookThen(shelfBook: ShelfBook, bookmarks: Boolean) {
        pendingPanel = if (bookmarks) "bookmarks" else "chapters"
        openShelfBook(shelfBook)
    }

    private fun toggleLanguage() {
        val next = if (settings.language == L10n.BM) L10n.EN else L10n.BM
        settings = settings.copy(language = next)
        L10n.set(next)
        persistSettings()
        applyPalette()
        homeMenu.invalidate()
        homeHeader.invalidate()
        if (settingsOpen) settingsPanel.rebuild()
        eink.apply(root, EinkController.Mode.FULL)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQ_OPEN = 41
        /** A, B, and C at 400ms, then the Direction A lockup holds. */
        private const val SPLASH_MS = 1800L
    }
}
