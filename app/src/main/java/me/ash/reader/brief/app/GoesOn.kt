package me.ash.reader.brief.app

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.infrastructure.di.ApplicationScope

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface GoesOnDependencies {
    @ApplicationScope fun scope(): CoroutineScope
}

/**
 * Lede (audit, 26 Dec, F93): what the reader asked for (save this, follow that) goes on when the page is left at once.
 * It ran in the page's own scope: Back within the second or two it takes, and the story was never saved, without a word.
 * What [work] returns is said, when Lede is still in front.
 */
fun Context.goesOn(work: suspend () -> String?): Job = goesOn(
    EntryPointAccessors.fromApplication(applicationContext, GoesOnDependencies::class.java).scope(), work,
)

internal fun Context.goesOn(scope: CoroutineScope, work: suspend () -> String?): Job {
    val app = applicationContext
    return scope.launch {
        val said = runCatching { work() }.getOrNull() ?: return@launch
        withContext(Dispatchers.Main) { ledeToast(app, said) }
    }
}
