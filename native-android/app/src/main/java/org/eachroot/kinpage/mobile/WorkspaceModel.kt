package org.eachroot.kinpage.mobile

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.time.LocalDate

internal enum class Presence { Unknown, Online, Offline, PhoneOffline, Attention }
@Immutable
internal data class RemoteSelection(val identity: String, val desktopId: String, val taskId: String)

@Immutable
internal data class TaskRow(
    val identity: String, val local: Publication?, val task: PublishTask?,
) {
    val key get() = local?.draftId ?: "$identity/${task?.desktopId}/${task?.id}"
    val title get() = task?.title ?: local?.title.orEmpty()
    val siteName get() = task?.siteName ?: local?.siteName.orEmpty()
    val updatedAt get() = task?.updatedAt ?: local?.updatedAt ?: 0
    val target get() = task?.let { RemoteSelection(identity, it.desktopId, it.id) }
}

internal class WorkspaceModel(application: Application) : AndroidViewModel(application) {
    private val app = application as KinPageApp
    private val edits = Mutex()
    private var refreshJob: Job? = null
    private var refreshAgain = false
    private var draftSaveJob: Job? = null
    private var pendingDraftSave: Triple<String, String, String>? = null
    private var lastArticlesSyncAt = 0L
    private var lastArticlesSyncKey: String? = null
    private var noticedTask: Pair<RemoteSelection, PublishTask>? by mutableStateOf(null)
    private var openedTask: RemoteSelection? = null
    private var editSequence = 0L
    private var creatingDraft = false
    private var phoneConnected = true

    var ready by mutableStateOf(false)
        private set
    var devices by mutableStateOf(Devices(emptyList(), null))
        private set
    var workspace by mutableStateOf<Workspace?>(null)
        private set
    var presence by mutableStateOf(Presence.Unknown)
        private set
    var connectionIssue by mutableStateOf<Issue?>(null)
        private set
    var actionIssue by mutableStateOf<Issue?>(null)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var connecting by mutableStateOf(false)
        private set
    var confirming by mutableStateOf(false)
        private set
    var loadingPhoto by mutableStateOf(false)
        private set
    var savingDraft by mutableStateOf(false)
        private set
    var draftSaveFailed by mutableStateOf(false)
        private set
    var drafts by mutableStateOf(emptyList<Draft>())
        private set
    var draft by mutableStateOf<Draft?>(null)
        private set
    private var localPublications by mutableStateOf(emptyList<Publication>())
    private var desktopTasks by mutableStateOf(emptyList<PublishTask>())
    var desktopArticles by mutableStateOf(emptyList<DesktopArticle>())
        private set
    var entries by mutableStateOf(emptyList<SavedEntry>())
        private set
    var sources by mutableStateOf(emptyList<Subscription>())
        private set
    var unreadBySource by mutableStateOf(emptyMap<String, Int>())
        private set
    var entry by mutableStateOf<SavedEntry?>(null)
        private set
    var readingFilter by mutableStateOf(ReadingFilter.All)
        private set
    var readingSource by mutableStateOf<String?>(null)
        private set
    var readingBusy by mutableStateOf(false)
        private set

    val activeDevice get() = devices.active
    private var localDay by mutableStateOf(LocalDate.now())
    val writingStats by derivedStateOf {
        val space = workspace
        val synced = space?.writingStats
        if (synced != null) {
            if (presence == Presence.Online) synced else synced.forOfflineDay(localDay)
        } else {
            val identity = activeDevice?.identity
            val liveSites = space?.sites.orEmpty().mapTo(hashSetOf()) { it.id }
            val matching = localPublications.filter {
                it.identity == identity && it.desktopId == space?.desktopId && it.siteId in liveSites
            }.mapTo(hashSetOf()) { it.draftId }
            val published = desktopTasks.filter {
                it.desktopId == space?.desktopId && it.siteId in liveSites && it.status == TaskStatus.completed
            }.mapTo(hashSetOf()) { it.siteId }
            computeWritingStats(
                drafts.filter { identity == null || !it.locked || it.id in matching },
                today = localDay,
                articles = desktopArticles.takeIf { space?.supportsArticles == true },
                publishedSites = published,
            )
        }
    }

    val taskRows: List<TaskRow> by derivedStateOf {
        val identity = activeDevice?.identity
        val local = localPublications.map { TaskRow(it.identity, it, it.task) }
        val remote = if (identity == null) emptyList() else desktopTasks.filter { task ->
            localPublications.none { it.matches(identity, task) }
        }.map { TaskRow(identity, null, it) }
        (local + remote).sortedByDescending { it.updatedAt }
    }

    init {
        viewModelScope.launch {
            try {
                selectSnapshot()
                schedulePending()
            } catch (error: Exception) {
                show(error)
            }
            try {
                loadWriting()
                loadReading()
            } catch (error: Exception) {
                show(error)
            } finally {
                ready = true
            }
            refresh()
        }
    }

    fun dismissIssue() { actionIssue = null }

    fun createDraft(copy: Draft? = null, opened: (String) -> Unit) {
        if (creatingDraft) return
        creatingDraft = true
        edit {
            try {
                val created = withContext(Dispatchers.IO) { app.store.createDraft(copy) }
                draftSaveFailed = false
                draft = created
                loadWriting()
                opened(created.id)
            } finally {
                creatingDraft = false
            }
        }
    }

    fun createDraftWithText(title: String, body: String, opened: (String) -> Unit) {
        if (creatingDraft) return
        creatingDraft = true
        edit {
            try {
                val created = withContext(Dispatchers.IO) { app.store.createDraftWithText(title, body) }
                draftSaveFailed = false
                draft = created
                loadWriting()
                opened(created.id)
            } finally {
                creatingDraft = false
            }
        }
    }

    fun openDraft(id: String) = edit {
        flushPendingDraftLocked()
        if (draft?.id != id) {
            draftSaveFailed = false
            draft = withContext(Dispatchers.IO) { app.store.draft(id) }
        }
    }

    fun changeDraft(id: String, title: String? = null, content: String? = null) {
        val current = draft?.takeIf { it.id == id && !it.locked } ?: return
        if (confirming) return
        val nextTitle = title ?: current.title
        val nextBody = content ?: current.content
        val now = System.currentTimeMillis()
        val updated = current.copy(
            title = nextTitle,
            content = nextBody,
            preview = nextBody.take(180),
            updatedAt = now,
            charCount = writingChars(nextBody),
        )
        draft = updated
        val currentList = drafts
        drafts = if (currentList.firstOrNull()?.id == id) {
            listOf(updated) + currentList.drop(1)
        } else {
            listOf(updated) + currentList.filterNot { it.id == id }
        }
        val sequence = ++editSequence
        pendingDraftSave = Triple(id, nextTitle, nextBody)
        savingDraft = true
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(350L)
            persistDraftSave(sequence)
        }
    }

    fun flushDraftSave() {
        if (pendingDraftSave == null) return
        val sequence = editSequence
        draftSaveJob?.cancel()
        draftSaveJob = null
        viewModelScope.launch {
            persistDraftSave(sequence)
        }
    }

    private suspend fun persistDraftSave(sequence: Long) {
        try {
            edits.withLock {
                flushPendingDraftLocked(expectedSequence = sequence)
            }
        } catch (error: Exception) {
            show(error)
        }
    }

    private suspend fun flushPendingDraftLocked(expectedSequence: Long? = null) {
        val pending = pendingDraftSave ?: return
        pendingDraftSave = null
        val (id, title, body) = pending
        try {
            withContext(Dispatchers.IO) { app.store.editDraft(id, title, body) }
            if (expectedSequence == null || expectedSequence == editSequence) {
                draftSaveFailed = false
            }
        } catch (error: Exception) {
            if (expectedSequence == null || expectedSequence == editSequence) {
                draftSaveFailed = true
            }
            throw error
        } finally {
            if (expectedSequence == null || expectedSequence == editSequence) {
                savingDraft = false
            }
        }
    }

    override fun onCleared() {
        val pending = pendingDraftSave
        pendingDraftSave = null
        draftSaveJob?.cancel()
        if (pending != null) {
            runCatching { app.store.editDraft(pending.first, pending.second, pending.third) }
        }
        super.onCleared()
    }

    fun pickPhoto(id: String, uri: Uri?) {
        if (confirming || loadingPhoto || draft?.id != id || draft?.locked == true) return
        loadingPhoto = true
        edit {
            try {
                flushPendingDraftLocked()
                val photo = withContext(Dispatchers.IO) {
                    uri?.let { importPhoto(app.contentResolver, it) }.also { app.store.attachPhoto(id, it) }
                }
                if (draft?.id == id) draft = draft?.copy(photo = photo)
            } finally {
                loadingPhoto = false
            }
        }
    }

    fun deleteDraft(id: String, deleted: () -> Unit) = edit {
        if (pendingDraftSave?.first == id) {
            pendingDraftSave = null
            draftSaveJob?.cancel()
            savingDraft = false
        }
        withContext(Dispatchers.IO) { app.store.deleteDraft(id) }
        if (draft?.id == id) draft = null
        loadWriting()
        deleted()
    }

    fun confirm(draftId: String, target: Site, expectedIdentity: String, expectedDesktop: String, done: () -> Unit) {
        if (confirming || loadingPhoto || draftSaveFailed) return
        val device = activeDevice?.takeIf { it.identity == expectedIdentity }
        val space = workspace?.takeIf { it.desktopId == expectedDesktop }
        if (device == null || space == null || presence == Presence.Attention) {
            actionIssue = Issue.WrongDesktop
            return
        }
        confirming = true
        edit {
            try {
                flushPendingDraftLocked()
                withContext(Dispatchers.IO) {
                    app.store.confirm(draftId, device, space, target)
                    app.schedule(draftId)
                }
                loadWriting(draftId)
                done()
                refresh(forceArticles = true)
            } finally {
                confirming = false
            }
        }
    }

    fun task(draftId: String): TaskRow? = localPublications.find { it.draftId == draftId }
        ?.let { TaskRow(it.identity, it, it.task) }

    fun task(target: RemoteSelection): TaskRow? {
        val row = taskRows.find { it.target == target }
        val detail = noticedTask?.takeIf { it.first == target }?.second
        return if (detail != null && (row?.task?.version ?: 0) < detail.version) {
            TaskRow(target.identity, row?.local, detail)
        } else row
    }

    fun openTask(target: RemoteSelection?) {
        openedTask = target
        if (target != null) refresh()
    }

    fun retry(draftId: String) {
        val local = localPublications.find { it.draftId == draftId } ?: return
        if (activeDevice?.identity != local.identity) {
            actionIssue = Issue.WrongDesktop
            return
        }
        app.schedule(draftId)
        refresh()
    }

    fun pair(offer: PairingOffer, name: String, done: () -> Unit) = connect(done) {
        val existing = app.vault.devices().list.find { it.identity == offer.identity }
        val pending = app.vault.devices().pending
        if (existing is DesktopConnection.Relay && pending?.matches(offer.identity) != true) {
            try {
                app.store.cacheWorkspace(existing.identity, app.desktop.workspace(existing))
                app.vault.select(existing.identity)
                return@connect
            } catch (error: KinPageError) {
                if (error.issue != Issue.Authentication && error.issue != Issue.WrongDesktop) throw error
            }
        }
        val saved = app.vault.savePairing(offer, name)
        app.vault.add(app.desktop.pair(offer, saved.token, name))
    }

    fun connectDirect(origin: String, name: String, password: String, done: () -> Unit) = connect(done) {
        val device = directConnection(origin, name, password)
        val workspace = app.desktop.workspace(device)
        app.store.cacheWorkspace(device.identity, workspace)
        app.vault.add(device)
    }

    fun selectDesktop(identity: String) = connect({}) { app.vault.select(identity) }
    fun forgetDesktop(identity: String) = connect({}) { app.vault.forget(identity) }

    private fun connect(done: () -> Unit, action: () -> Unit) {
        if (connecting) return
        connecting = true
        actionIssue = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO, block = { action() })
                selectSnapshot()
                activeDevice?.let { schedulePending(it.identity) }
                done()
                refresh()
            } catch (error: Exception) {
                devices = withContext(Dispatchers.IO) { runCatching { app.vault.devices() }.getOrDefault(devices) }
                show(error)
            } finally {
                connecting = false
            }
        }
    }

    private suspend fun selectSnapshot() {
        val state = withContext(Dispatchers.IO) {
            val devices = app.vault.devices()
            val device = devices.active
            val identity = device?.identity
            val space = identity?.let(app.store::workspace)
                ?.takeIf { device !is DesktopConnection.Relay || it.desktopId == device.desktopId }
            val tasks = if (identity != null && space != null) app.store.tasks(identity, space.desktopId) else emptyList()
            val articles = if (identity != null && space != null && space.supportsArticles) {
                app.store.desktopArticles(identity, space.desktopId)
            } else emptyList()
            Pair(Triple(devices, space, tasks), articles)
        }
        devices = state.first.first
        workspace = state.first.second
        desktopTasks = state.first.third
        desktopArticles = state.second
        presence = if (state.first.first.active != null && !phoneConnected) Presence.PhoneOffline else Presence.Unknown
        connectionIssue = null
    }

    private suspend fun schedulePending(identity: String? = null) = withContext(Dispatchers.IO) {
        val connected = app.vault.devices().list.map(DesktopConnection::identity).toSet()
        app.store.publications().filter {
            (identity == null || it.identity == identity) && it.identity in connected && it.task == null && it.blocked == null
        }.forEach { app.schedule(it.draftId) }
    }

    fun phoneNetworkChanged(connected: Boolean) {
        phoneConnected = connected
        if (!connected) {
            if (activeDevice != null) {
                presence = Presence.PhoneOffline
                connectionIssue = null
            }
            return
        }
        if (presence == Presence.PhoneOffline) presence = Presence.Unknown
        refresh()
    }

    fun refresh(forceArticles: Boolean = false) {
        localDay = LocalDate.now()
        if (!ready || !phoneConnected) return
        if (refreshJob?.isActive == true) {
            refreshAgain = true
            return
        }
        val chosen = activeDevice ?: return
        val open = openedTask
        refreshJob = viewModelScope.launch {
            refreshing = true
            try {
                val loaded = withContext(Dispatchers.IO) { app.desktop.workspace(chosen) }
                if (activeDevice !== chosen || !phoneConnected) return@launch
                withContext(Dispatchers.IO) { app.store.cacheWorkspace(chosen.identity, loaded) }
                if (activeDevice !== chosen || !phoneConnected) return@launch
                if (workspace?.desktopId != loaded.desktopId) {
                    desktopArticles = emptyList()
                    desktopTasks = emptyList()
                    lastArticlesSyncKey = null
                    lastArticlesSyncAt = 0L
                }
                workspace = loaded
                presence = Presence.Online
                connectionIssue = null
                refreshPublications(chosen, loaded, open, forceArticles)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                if (activeDevice === chosen && phoneConnected) {
                    val issue = (error as? KinPageError)?.issue ?: Issue.Response
                    connectionIssue = issue
                    presence = if (issue == Issue.Offline || issue == Issue.Timeout) Presence.Offline else Presence.Attention
                }
            } finally {
                refreshing = false
                refreshJob = null
                if (refreshAgain) {
                    refreshAgain = false
                    refresh()
                }
            }
        }
    }

    private suspend fun refreshPublications(
        chosen: DesktopConnection,
        workspace: Workspace,
        open: RemoteSelection?,
        forceArticles: Boolean = false,
    ) {
        val previousArticles = desktopArticles
        val syncKey = "${chosen.identity}/${workspace.desktopId}"
        val now = System.currentTimeMillis()
        val cached = withContext(Dispatchers.IO) {
            val local = app.store.publications().filter { it.identity == chosen.identity && it.desktopId == workspace.desktopId }
            if (activeDevice !== chosen) return@withContext emptyList<PublishTask>() to previousArticles
            local.filter { it.task == null && it.blocked == null }.take(2).forEach {
                app.schedule(it.draftId)
                try {
                    app.deliver(it.draftId, updateAccepted = false)
                } catch (_: KinPageError) {
                    // The queue retains the immutable original request or records a definite rejection.
                }
            }
            val tasks = app.desktop.tasks(chosen, workspace.desktopId)
            app.store.cacheTasks(chosen.identity, workspace.desktopId, tasks)
            val indexed = tasks.associateBy(PublishTask::id)
            var newlyCompleted = false
            local.forEach { item ->
                item.task?.let { indexed[it.id] }?.let { latest ->
                    val prevFinished = item.task.status.finished
                    app.store.rememberPublication(item, latest)
                    if (!prevFinished && latest.status.finished) {
                        app.notifier.notifyTask(latest)
                        if (latest.status == TaskStatus.completed) newlyCompleted = true
                    }
                }
            }
            val shouldSyncArticles = workspace.supportsArticles && (
                forceArticles ||
                    newlyCompleted ||
                    lastArticlesSyncKey != syncKey ||
                    now - lastArticlesSyncAt >= 120_000L
                )
            val syncedArticles = when {
                !workspace.supportsArticles -> emptyList()
                shouldSyncArticles -> runCatching {
                    val fresh = app.desktop.articles(chosen, workspace.desktopId)
                    if (fresh != previousArticles) {
                        app.store.replaceDesktopArticles(chosen.identity, workspace.desktopId, fresh)
                    }
                    lastArticlesSyncKey = syncKey
                    lastArticlesSyncAt = System.currentTimeMillis()
                    fresh
                }.getOrElse {
                    app.store.desktopArticles(chosen.identity, workspace.desktopId)
                }
                else -> previousArticles
            }
            app.store.tasks(chosen.identity, workspace.desktopId) to syncedArticles
        }
        if (activeDevice !== chosen) return
        desktopTasks = cached.first
        desktopArticles = cached.second
        loadWriting()
        if (open?.identity == chosen.identity && open.desktopId == workspace.desktopId) {
            val detail = withContext(Dispatchers.IO) { app.desktop.task(chosen, open.desktopId, open.taskId) }
            withContext(Dispatchers.IO) {
                app.store.cacheTasks(chosen.identity, open.desktopId, listOf(detail))
                app.store.publications().find { it.matches(chosen.identity, detail) && it.task?.id == detail.id }
                    ?.let { app.store.rememberPublication(it, detail) }
            }
            if (openedTask == open && activeDevice === chosen) noticedTask = open to detail
        }
    }

    private suspend fun loadWriting(reloadDraftId: String? = null) {
        val data = withContext(Dispatchers.IO) {
            Triple(app.store.drafts(), app.store.publications(), reloadDraftId?.let(app.store::draft))
        }
        drafts = data.first
        localPublications = data.second
        if (draft?.id == reloadDraftId && reloadDraftId != null) draft = data.third
    }

    fun filterReading(filter: ReadingFilter, source: String? = readingSource) {
        readingFilter = filter
        readingSource = source
        readAction { loadReading() }
    }

    fun addFeed(url: String, done: () -> Unit) = feedAction {
        withContext(Dispatchers.IO) { app.store.saveFeed(app.feeds.load(url), null) }
        readingSource = null
        loadReading()
        done()
    }

    fun refreshFeeds() = feedAction {
        val selected = sources.filter { readingSource == null || it.id == readingSource }
        val semaphore = Semaphore(4)
        val errors = coroutineScope {
            selected.map { source ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        try {
                            app.store.saveFeed(app.feeds.load(source.url, discover = false), source.id)
                            null
                        } catch (error: KinPageError) {
                            error
                        }
                    }
                }
            }.awaitAll()
        }
        loadReading()
        errors.filterNotNull().lastOrNull()?.let { throw it }
    }

    fun removeFeed(id: String) = readAction {
        withContext(Dispatchers.IO) { app.store.deleteSubscription(id) }
        if (readingSource == id) readingSource = null
        loadReading()
    }

    fun openEntry(ref: EntryRef) = readAction {
        entry = withContext(Dispatchers.IO) {
            app.store.setRead(ref, true)
            app.store.entry(ref)
        }
        loadReading()
    }

    fun setStarred(item: SavedEntry) = readAction {
        entry = withContext(Dispatchers.IO) {
            app.store.setStarred(item.ref, !item.starred)
            app.store.entry(item.ref)
        }
        loadReading()
    }

    fun markUnread(item: SavedEntry, done: () -> Unit) = readAction {
        withContext(Dispatchers.IO) { app.store.setRead(item.ref, false) }
        loadReading()
        done()
    }

    fun markAllRead() = readAction {
        val source = readingSource
        withContext(Dispatchers.IO) { app.store.markAllRead(source) }
        loadReading()
    }

    fun importOpml(xml: String, done: (Int, Int) -> Unit) = feedAction {
        val urls = parseOpmlFeedUrls(xml)
        val semaphore = Semaphore(4)
        val results = coroutineScope {
            urls.map { url ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        try {
                            app.store.saveFeed(app.feeds.load(url, discover = false), null)
                            true
                        } catch (_: Exception) {
                            false
                        }
                    }
                }
            }.awaitAll()
        }
        val imported = results.count { it }
        val failed = results.size - imported
        loadReading()
        done(imported, failed)
    }

    private suspend fun loadReading() {
        val filter = readingFilter
        val source = readingSource
        val result = withContext(Dispatchers.IO) {
            Triple(app.store.subscriptions(), app.store.entries(filter, source), app.store.unreadCounts())
        }
        if (filter == readingFilter && source == readingSource) {
            sources = result.first
            entries = result.second
            unreadBySource = result.third
        }
    }

    private fun feedAction(action: suspend () -> Unit) {
        if (readingBusy) return
        readingBusy = true
        readAction {
            try {
                action()
            } finally {
                readingBusy = false
            }
        }
    }

    private fun edit(action: suspend () -> Unit) = readAction { edits.withLock { action() } }

    private fun readAction(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (error: Exception) {
                show(error)
            }
        }
    }

    private fun show(error: Exception) {
        if (error is CancellationException) throw error
        actionIssue = (error as? KinPageError)?.issue ?: Issue.Storage
    }
}

private fun Publication.matches(identity: String, task: PublishTask): Boolean = this.identity == identity &&
    desktopId == task.desktopId && uuid(siteId) == task.siteId && uuid(draftId) == task.articleId && task.source == "mobile"
