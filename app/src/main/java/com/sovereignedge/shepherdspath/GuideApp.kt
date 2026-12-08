package com.sovereignedge.shepherdspath

import android.app.Application
import com.sovereignedge.shepherdspath.ai.ClaudeService
import com.sovereignedge.shepherdspath.ai.Generator
import com.sovereignedge.shepherdspath.data.ContentPack
import com.sovereignedge.shepherdspath.data.Draft
import com.sovereignedge.shepherdspath.data.Kind
import com.sovereignedge.shepherdspath.data.Marker
import com.sovereignedge.shepherdspath.data.Playthrough
import com.sovereignedge.shepherdspath.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class GuideApp : Application() {
    lateinit var repo: Repo
    lateinit var secrets: SecretStore
    lateinit var settings: Settings
    lateinit var claude: ClaudeService
    lateinit var generator: Generator
    lateinit var xbox: com.sovereignedge.shepherdspath.sync.XboxSync
    lateinit var steam: com.sovereignedge.shepherdspath.sync.SteamSync

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** The player's own map picture, copied into app storage when they import one. */
    val mapFile: File get() = File(filesDir, "map.jpg")

    override fun onCreate() {
        super.onCreate()
        secrets = SecretStore(this)
        settings = Settings(this, secrets)
        repo = Repo(this)
        claude = ClaudeService(settings)
        generator = Generator(scope, repo, settings, claude)
        xbox = com.sovereignedge.shepherdspath.sync.XboxSync(this, scope, repo, secrets)
        steam = com.sovereignedge.shepherdspath.sync.SteamSync(scope, repo) { xbox.rules }
        loadBuiltInGuide()
        scope.launch(Dispatchers.IO) { ensureActivePlaythrough() }
    }

    /**
     * Keeps a playthrough open whenever one exists: after a backup is restored (settings are not backed up) or the
     * open one is deleted, the most recently created one takes over instead of the app looking empty.
     */
    suspend fun ensureActivePlaythrough() = withContext(Dispatchers.IO) {
        val active = settings.current.activePlaythrough
        if (active != 0L && repo.playthroughNow(active) != null) return@withContext
        settings.setActivePlaythrough(repo.playthroughsNow().maxByOrNull { it.created }?.id ?: 0L)
    }

    /** Loads the bundled guide on first run and after an update that carries a newer one. */
    fun loadBuiltInGuide(force: Boolean = false) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val pack = ContentPack.read(this@GuideApp)
                if (force || pack.version > settings.current.packVersion) {
                    repo.importPack(pack.rows, pack.skipped)
                    settings.setPackVersion(pack.version)
                }
            }.onFailure { android.util.Log.e("ShepherdsPath", "Built-in guide failed to load", it) }
        }
    }

    /**
     * Debug builds only: a realistic playthrough on the built-in guide, for store screenshots. A few lands in, with a
     * cult style chosen and a few collections started.
     */
    suspend fun seedShowcase() {
        val setup = com.sovereignedge.shepherdspath.data.Setup(
            styles = listOf("story", "crusader"),
            goals = com.sovereignedge.shepherdspath.data.Style.goalsFor(listOf("story", "crusader")),
            build = "benevolent", difficulty = "medium", mode = "solo",
        )
        val id = repo.savePlaythrough(Playthrough(0, "First flock", setup.styleLine(), setup.buildLine(), "", System.currentTimeMillis(), setup))
        settings.setActivePlaythrough(id)
        val story = com.sovereignedge.shepherdspath.sync.Catchup.story(repo.entriesNow(Kind.MISSION, id))
        story.take(8).forEach { repo.setEntryDone(id, it.id, true) }
        repo.entriesNow(Kind.TAROT, id).take(9).forEach { repo.setEntryDone(id, it.id, true) }
        repo.entriesNow(Kind.FOLLOWER, id).take(14).forEach { repo.setEntryDone(id, it.id, true) }
        repo.addJournalNote(id, "Need more Crystal Doctrine Stones before Anura's bishop. Keep the farm stocked.")
    }

    /** Debug builds only: obviously fake rows for looking at the screens without spending API credit. */
    suspend fun seedDemo() {
        val note = "Placeholder row for trying the app; not real game content."
        repo.addDrafts(
            Kind.MISSION,
            (1..3).map { Draft("Darkwood", "Sample story step $it", note, "Darkwood") } +
                (4..5).map { Draft("Anura", "Sample story step $it", note, "Anura") },
        )
        repo.addDrafts(Kind.TAROT, (1..6).map { Draft("Base", "Sample card $it", "Placeholder effect.") })
        repo.addDrafts(Kind.SIDE, (1..2).map { Draft("Darkwood", "Sample side quest $it", "Placeholder.", "Darkwood") })
        repo.addDrafts(Kind.POI, listOf(Draft("Places", "Sample shop", "Placeholder location.", "")))
        repo.addDrafts(Kind.REFERENCE, listOf("Food", "Traits").flatMap { c -> (1..3).map { Draft(c, "Sample $c page $it", "Placeholder facts.") } })
        val playthrough = repo.savePlaythrough(Playthrough(0, "Sample run", "Story first", "Placeholder style: benevolent", "", 0))
        settings.setActivePlaythrough(playthrough)
        repo.entriesNow(Kind.MISSION).firstOrNull()?.let {
            repo.setEntryDone(playthrough, it.id, true)
            repo.setBody(it.id, "## Sample walkthrough\n\n1. This is **placeholder** text.\n2. Real pages come from the built-in guide.\n\n### Sources\n- [Example](https://example.com)", com.sovereignedge.shepherdspath.data.Source.USER)
        }
        repo.saveMarker(Marker(0, "Sample treasure", "Sample pin", "Placeholder note.", 0.35f, 0.4f))
        val shop = repo.saveMarker(Marker(0, "Shops", "Sample shop", "", 0.62f, 0.55f))
        repo.setMarkerDone(playthrough, shop, true)
    }
}
