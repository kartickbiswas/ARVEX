package com.arvex.gaming.core.data.activity

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arvex.gaming.core.domain.GameIdentity
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserOverrideState
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real Room behaviour: transactional writes, bounded reads, deterministic ordering, persistence
 * and concurrency. Each test uses its own in-memory database, so no user data is touched.
 */
@RunWith(AndroidJUnit4::class)
class RoomGameActivityRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var database: ArvexActivityDatabase
    private lateinit var repository: RoomGameActivityRepository

    private val game = GameIdentity(PlatformId.Android, "com.example.game")
    private val base = Instant.parse("2026-12-13T10:00:00Z")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, ArvexActivityDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomGameActivityRepository(database.gameActivityDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun unknown_game_reports_zero_and_no_timestamp() = runBlocking {
        assertEquals(0, repository.observeLaunchCount(game).first())
        assertNull(repository.observeLastLaunch(game).first())
        assertNull(repository.observeActivity(game).first())
        assertTrue(repository.observeLaunchEvents(game).first().isEmpty())
    }

    @Test
    fun first_dispatch_writes_summary_and_one_event() = runBlocking {
        repository.recordSuccessfulDispatch(game, base)

        val summary = repository.observeActivity(game).first()!!
        assertEquals(base, summary.firstLaunchAt)
        assertEquals(base, summary.lastLaunchAt)
        assertEquals(1, summary.launchCount)
        assertEquals(1, repository.observeLaunchEvents(game).first().size)
    }

    @Test
    fun repeated_dispatch_keeps_first_time_and_updates_last_and_count() = runBlocking {
        repository.recordSuccessfulDispatch(game, base)
        repository.recordSuccessfulDispatch(game, base.plusSeconds(30))
        repository.recordSuccessfulDispatch(game, base.plusSeconds(90))

        val summary = repository.observeActivity(game).first()!!
        assertEquals(base, summary.firstLaunchAt)
        assertEquals(base.plusSeconds(90), summary.lastLaunchAt)
        assertEquals(3, summary.launchCount)
    }

    @Test
    fun events_are_newest_first_and_equal_timestamps_use_the_event_id() = runBlocking {
        repository.recordSuccessfulDispatch(game, base)
        repository.recordSuccessfulDispatch(game, base.plusSeconds(10))
        repository.recordSuccessfulDispatch(game, base.plusSeconds(10))

        val events = repository.observeLaunchEvents(game).first()

        assertEquals(3, events.size)
        assertEquals(base.plusSeconds(10), events[0].dispatchedAt)
        assertEquals(base.plusSeconds(10), events[1].dispatchedAt)
        assertTrue(events[0].id > events[1].id)
        assertEquals(base, events[2].dispatchedAt)
    }

    @Test
    fun recent_games_are_unique_and_newest_first() = runBlocking {
        val second = GameIdentity(PlatformId.Android, "com.example.second")
        repository.recordSuccessfulDispatch(game, base)
        repository.recordSuccessfulDispatch(second, base.plusSeconds(5))
        repository.recordSuccessfulDispatch(game, base.plusSeconds(10))

        val recent = repository.observeRecent().first()

        assertEquals(listOf(game, second), recent.map { it.identity })
        assertEquals(2, recent.size)
    }

    @Test
    fun equal_recent_timestamps_have_a_deterministic_fallback() = runBlocking {
        val second = GameIdentity(PlatformId.Android, "com.example.second")
        repository.recordSuccessfulDispatch(second, base)
        repository.recordSuccessfulDispatch(game, base)

        val recent = repository.observeRecent().first()

        assertEquals(listOf(game, second), recent.map { it.identity })
    }

    @Test
    fun the_same_identifier_on_two_platforms_is_isolated() = runBlocking {
        val steamCopy = GameIdentity(PlatformId.Steam, "com.example.game")
        repository.recordSuccessfulDispatch(game, base)
        repository.recordSuccessfulDispatch(steamCopy, base.plusSeconds(1))

        assertEquals(1, repository.observeLaunchCount(game).first())
        assertEquals(1, repository.observeLaunchCount(steamCopy).first())
        assertEquals(2, repository.observeRecent().first().size)
    }

    @Test
    fun clearing_one_game_keeps_other_activity() = runBlocking {
        val other = GameIdentity(PlatformId.Android, "com.example.other")
        repository.recordSuccessfulDispatch(game, base)
        repository.recordSuccessfulDispatch(other, base)

        repository.clearGame(game)

        assertNull(repository.observeActivity(game).first())
        assertTrue(repository.observeLaunchEvents(game).first().isEmpty())
        assertEquals(1, repository.observeLaunchCount(other).first())
        assertEquals(listOf(other), repository.observeRecent().first().map { it.identity })
    }

    @Test
    fun clearing_all_removes_summaries_and_events() = runBlocking {
        val other = GameIdentity(PlatformId.Android, "com.example.other")
        repository.recordSuccessfulDispatch(game, base)
        repository.recordSuccessfulDispatch(other, base)

        repository.clearAll()

        assertTrue(repository.observeRecent().first().isEmpty())
        assertTrue(repository.observeLaunchEvents(game).first().isEmpty())
        assertTrue(repository.observeLaunchEvents(other).first().isEmpty())
    }

    @Test
    fun event_history_is_bounded_by_the_query_limit() = runBlocking {
        repeat(60) { index ->
            repository.recordSuccessfulDispatch(game, base.plusSeconds(index.toLong()))
        }

        assertEquals(5, repository.observeLaunchEvents(game, limit = 5).first().size)
        assertEquals(60, repository.observeLaunchCount(game).first())
    }

    @Test
    fun concurrent_writes_do_not_lose_launches() = runBlocking {
        coroutineScope {
            repeat(50) {
                launch(Dispatchers.IO) {
                    repository.recordSuccessfulDispatch(game, base)
                }
            }
        }

        assertEquals(50, repository.observeLaunchCount(game).first())
        assertEquals(50, repository.observeLaunchEvents(game, limit = 100).first().size)
    }

    @Test
    fun history_survives_database_recreation() = runBlocking {
        val name = "arvex_activity_test.db"
        context.deleteDatabase(name)
        val first = Room.databaseBuilder(context, ArvexActivityDatabase::class.java, name)
            .allowMainThreadQueries()
            .build()
        try {
            RoomGameActivityRepository(first.gameActivityDao())
                .recordSuccessfulDispatch(game, base)
        } finally {
            first.close()
        }

        val reopened = Room.databaseBuilder(context, ArvexActivityDatabase::class.java, name)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = RoomGameActivityRepository(reopened.gameActivityDao())
            assertEquals(1, withTimeout(5_000) { repository.observeLaunchCount(game).first() })
            assertEquals(base, repository.observeLastLaunch(game).first())
        } finally {
            reopened.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun a_clock_that_moves_backwards_never_makes_last_launch_earlier_than_first() = runBlocking {
        repository.recordSuccessfulDispatch(game, base.plusSeconds(60))
        repository.recordSuccessfulDispatch(game, base)

        val summary = repository.observeActivity(game).first()!!
        assertEquals(base.plusSeconds(60), summary.firstLaunchAt)
        assertEquals(base.plusSeconds(60), summary.lastLaunchAt)
        assertEquals(2, summary.launchCount)
        // The event rows keep the true wall-clock times; only the summary stays monotonic.
        val events = repository.observeLaunchEvents(game).first()
        assertEquals(base.plusSeconds(60), events[0].dispatchedAt)
        assertEquals(base, events[1].dispatchedAt)
    }

    @Test
    fun concurrent_writes_keep_summary_and_events_consistent() = runBlocking {
        coroutineScope {
            repeat(40) {
                launch(Dispatchers.IO) {
                    repository.recordSuccessfulDispatch(game, base)
                }
            }
        }

        val summary = repository.observeActivity(game).first()!!
        assertEquals(40, summary.launchCount)
        assertEquals(40, repository.observeLaunchEvents(game, limit = 100).first().size)
        assertEquals(base, summary.firstLaunchAt)
        assertEquals(base, summary.lastLaunchAt)
    }

    @Test
    fun visible_recent_applies_the_limit_after_filtering() = runBlocking {
        val visibleNewest = gameIdentity("com.example.visible1")
        val hiddenNewest = gameIdentity("com.example.hidden")
        val visibleSecond = gameIdentity("com.example.visible2")
        val visibleThird = gameIdentity("com.example.visible3")
        repository.recordSuccessfulDispatch(visibleNewest, base.plusSeconds(40))
        repository.recordSuccessfulDispatch(hiddenNewest, base.plusSeconds(30))
        repository.recordSuccessfulDispatch(visibleSecond, base.plusSeconds(20))
        repository.recordSuccessfulDispatch(visibleThird, base.plusSeconds(10))

        val library = listOf(
            gameOf(visibleNewest),
            gameOf(hiddenNewest, userOverride = UserOverrideState.HIDDEN),
            gameOf(visibleSecond),
            gameOf(visibleThird),
        )

        val visible = repository.observeVisibleRecent(library, limit = 2).first()

        // Limit-first would have spent one of the two slots on the hidden game.
        assertEquals(listOf(visibleNewest, visibleSecond), visible.map { it.identity })
        // The hidden game's history is still stored.
        assertEquals(1, repository.observeLaunchCount(hiddenNewest).first())
    }

    @Test
    fun visible_recent_fills_the_limit_past_more_than_one_hidden_page() = runBlocking {
        // More hidden newest rows than MAX_RECENT_LIMIT (500): the visible limit must still be
        // filled from older rows, not starved by the first bounded page.
        val hiddenCount = 505
        val visibleLimit = 3
        repeat(hiddenCount) { index ->
            repository.recordSuccessfulDispatch(
                identity = gameIdentity("com.example.hidden$index"),
                dispatchedAt = base.plusSeconds((hiddenCount - index).toLong()),
            )
        }
        val visibleOldest = listOf("com.example.v0", "com.example.v1", "com.example.v2")
            .mapIndexed { index, pkg ->
                val id = gameIdentity(pkg)
                repository.recordSuccessfulDispatch(id, base.plusSeconds(index.toLong()))
                id
            }
        val library = buildList {
            repeat(hiddenCount) { index ->
                add(gameOf(gameIdentity("com.example.hidden$index"), userOverride = UserOverrideState.HIDDEN))
            }
            visibleOldest.forEach { add(gameOf(it)) }
        }

        val visible = repository.observeVisibleRecent(library, limit = visibleLimit).first()

        assertEquals(visibleLimit, visible.size)
        assertEquals(visibleOldest.reversed(), visible.map { it.identity })
    }

    @Test
    fun clearing_activity_does_not_touch_favorites_or_overrides() = runBlocking {
        val favorites = com.arvex.gaming.core.data.game.DataStoreGameFavoritesRepository(
            androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(
                scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO),
                produceFile = {
                    java.io.File(context.cacheDir, "test_favorites_${System.nanoTime()}.preferences_pb")
                },
            ),
        )
        val overrides = com.arvex.gaming.core.data.game.DataStoreUserGameOverridesRepository(
            androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(
                scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO),
                produceFile = {
                    java.io.File(context.cacheDir, "test_overrides_${System.nanoTime()}.preferences_pb")
                },
            ),
        )
        val pkg = PackageName("com.example.favorite")
        favorites.add(pkg)
        overrides.hide(pkg)
        repository.recordSuccessfulDispatch(GameIdentity.android(pkg), base)

        repository.clearGame(GameIdentity.android(pkg))

        assertEquals(listOf(pkg), favorites.favorites.first().toList())
        assertEquals(
            com.arvex.gaming.core.model.UserOverrideState.HIDDEN,
            overrides.overrides.first()[pkg]?.effective,
        )
        assertNull(repository.observeActivity(GameIdentity.android(pkg)).first())
    }

    private fun gameIdentity(packageName: String) = GameIdentity(PlatformId.Android, packageName)

    private fun gameOf(
        identity: GameIdentity,
        userOverride: UserOverrideState = UserOverrideState.NONE,
    ) = Game(
        packageName = PackageName(identity.gameId),
        displayName = identity.gameId.substringAfterLast('.'),
        launchComponent = null,
        category = GameCategory.GAME,
        classificationSource = GameClassificationSource.ANDROID_CATEGORY,
        userOverride = userOverride,
        availability = GameAvailability.AVAILABLE,
    )
}
