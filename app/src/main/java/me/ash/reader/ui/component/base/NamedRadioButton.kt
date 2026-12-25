package me.ash.reader.ui.component.base

import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import me.ash.reader.ui.page.settings.LocalSwitchLabel

/** Lede (25 Dec, TalkBack): a radio button that says which choice it is, by its row's title unless [label] is given. */
@Composable
fun NamedRadioButton(selected: Boolean, label: String? = LocalSwitchLabel.current, onClick: () -> Unit) = RadioButton(
    selected = selected, onClick = onClick,
    modifier = if (label.isNullOrBlank()) Modifier else Modifier.semantics { contentDescription = label },
)
