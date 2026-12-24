package me.ash.reader.brief.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.backup.ledePrefs
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext

/**
 * Lede: the header of Briefing, and of For you when it has no picture of the day.
 *  - Expressive: a time-of-day greeting over a big title.
 *  - Classic: a newspaper masthead (the date in small capitals, a serif title, a rule).
 *  - With glass on, either one sits on a frosted strip.
 */
@Composable
fun LedeHeader(
    title: String,
    modifier: Modifier = Modifier,
    /** A line under the title, such as "12 stories · 30 sources". */
    countLine: String? = null,
    /** Chips or other controls; with glass on they share the frosted strip. */
    below: (@Composable () -> Unit)? = null,
) {
    val classic = BriefStyle.design == DesignStyle.Classic
    val glass = me.ash.reader.brief.ui.glass.glassActive()
    Column(modifier.fillMaxWidth()) {
        if (classic) ClassicMasthead(title, countLine) else ExpressiveGreeting(title, if (glass) null else countLine)
        val strip: @Composable () -> Unit = {
            Column(Modifier.padding(vertical = 10.dp)) {
                if (glass && !classic && countLine != null) {
                    Text(
                        countLine,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = if (below != null) 6.dp else 0.dp),
                    )
                }
                below?.invoke()
            }
        }
        if (glass && (below != null || (!classic && countLine != null))) {
            // Glass: the count line and the chips on a frosted strip under the title.
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) { strip() }
        } else if (below != null) {
            Column(Modifier.padding(horizontal = 8.dp)) { below() }
        }
    }
}

private fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }
}

/** Lede: the name the greeting uses ("Good morning, Anshul"); tap the greeting to set it. */
object LedeProfile {
    var name by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set
    private var ready = false
    fun init(context: Context) {
        if (ready) return
        ready = true
        name = prefs(context).getString("name", null)?.takeIf { it.isNotBlank() }
    }
    fun setName(context: Context, value: String?) {
        name = value?.trim()?.takeIf { it.isNotEmpty() }
        prefs(context).edit().putString("name", name).apply()
    }
    private fun prefs(context: Context) =
        context.applicationContext.ledePrefs("lede_profile")
}

@Composable
private fun ExpressiveGreeting(title: String, countLine: String?) {
    val context = LocalContext.current
    LedeProfile.init(context)
    var asking by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp)) {
        Text(
            greeting() + (LedeProfile.name?.let { ", $it" } ?: ""),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { asking = true },
        )
        Text(
            title,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 2.dp),
        )
        if (countLine != null) {
            Text(
                countLine,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
    if (asking) {
        var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(LedeProfile.name.orEmpty()) }
        InWindowAlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_your_name)) },
            text = {
                Column {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_for_the_greeting_at_the_top), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = text, onValueChange = { text = it }, singleLine = true,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            },
            confirmButton = { TextButton(onClick = { LedeProfile.setName(context, text); asking = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save)) } },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
        )
    }
}

@Composable
private fun ClassicMasthead(title: String, countLine: String?) {
    val date = SimpleDateFormat("EEEE, d MMMM yyyy", me.ash.reader.brief.ui.ledeLocale()).format(Date()).uppercase(me.ash.reader.brief.ui.ledeLocale())
    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp)) {
        Text(
            date,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            title,
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
        // Double rule, then the count in small capitals, as on a newspaper's front page.
        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f), modifier = Modifier.padding(top = 2.dp))
        if (countLine != null) {
            Text(
                countLine.uppercase(me.ash.reader.brief.ui.ledeLocale()),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
