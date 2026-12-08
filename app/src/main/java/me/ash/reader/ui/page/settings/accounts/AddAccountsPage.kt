package me.ash.reader.ui.page.settings.accounts

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.brief.accounts.AccountChooserHost
import me.ash.reader.ui.page.settings.accounts.addition.AddLocalAccountDialog
import me.ash.reader.ui.page.settings.accounts.addition.AdditionViewModel

/**
 * Lede (8 Dec): adding an account is the three-tab chooser (Local, Self host, Service) in
 * brief/accounts/AccountChooser.kt. Read You's plain list is gone.
 */
@Composable
fun AddAccountsPage(
    additionViewModel: AdditionViewModel = hiltViewModel(),
    onBack: () -> Unit,
    navigateToAccountDetails: (Int) -> Unit,
) {
    AccountChooserHost(
        firstRun = false,
        onLocal = { additionViewModel.showAddLocalAccountDialog() },
        onAdded = { onBack(); navigateToAccountDetails(it) },
        onBack = onBack,
        addition = additionViewModel,
    )
    AddLocalAccountDialog(onBack, navigateToAccountDetails)
}
