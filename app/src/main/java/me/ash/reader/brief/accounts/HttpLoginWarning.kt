package me.ash.reader.brief.accounts

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.app.LocalNetwork

/** Lede (audit, 24 Dec, SEC-04): what typing a server address without https means for the login sent to it. */
enum class HttpLoginRisk(val text: String) {
    /** An http address on the home network: common for a server on one's own computer, and only neighbours could listen. */
    Home("This address is not encrypted (http). That is usual for a server at home; away from home, use https."),
    /** An http address out on the internet: the password crosses it in the open. */
    Open("This address is not encrypted (http): your user name and password would travel in the open. Use https if the server has it."),
    ;

    companion object {
        fun of(url: String, isLocal: (String) -> Boolean = { LocalNetwork.isLocalAddress(it) }): HttpLoginRisk? {
            val address = url.trim()
            if (!address.startsWith("http://", ignoreCase = true)) return null
            return if (isLocal(address)) Home else Open
        }
    }
}

/** One quiet line under the server address field; nothing at all for an https address. Lede still connects either way. */
@Composable
fun HttpLoginWarning(url: String) {
    val risk = HttpLoginRisk.of(url) ?: return
    Text(
        risk.text,
        style = MaterialTheme.typography.bodySmall,
        color = if (risk == HttpLoginRisk.Open) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
}
