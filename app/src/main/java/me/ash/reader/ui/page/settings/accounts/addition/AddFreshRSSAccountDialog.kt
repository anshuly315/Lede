@file:OptIn(ExperimentalMaterial3ExpressiveApi::class) // Brief You

package me.ash.reader.ui.page.settings.accounts.addition

import android.app.Activity
import android.security.KeyChain
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LoadingIndicator // Brief You
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.account.security.FreshRSSSecurityKey
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.component.base.RYOutlineTextField
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.common.RouteName
import me.ash.reader.ui.page.settings.accounts.AccountViewModel
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalResources
import me.ash.reader.brief.accounts.AccountPreset
import me.ash.reader.brief.accounts.HttpLoginWarning
import me.ash.reader.brief.accounts.SignInProblem
import me.ash.reader.brief.accounts.rememberSignIn
import me.ash.reader.brief.ui.BriefLoading

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AddFreshRSSAccountDialog(
    onBack: () -> Unit,
    onNavigateToAccountDetails: (Int) -> Unit,
    viewModel: AdditionViewModel = hiltViewModel(),
    accountViewModel: AccountViewModel = hiltViewModel(),
) {
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    val focusManager = LocalFocusManager.current
    val uiState = viewModel.additionUiState.collectAsStateValue()
    val accountUiState = accountViewModel.accountUiState.collectAsStateValue()
    val signIn = rememberSignIn(uiState.addFreshRSSAccountDialogVisible) // Lede (audit, 25 Dec): asks for the home network, says what went wrong
    val scope = rememberCoroutineScope()

    var freshRSSServerUrl by rememberSaveable { mutableStateOf("") }
    var freshRSSUsername by rememberSaveable { mutableStateOf("") }
    var freshRSSPassword by rememberSaveable { mutableStateOf("") }
    var freshRSSClientCertificateAlias by rememberSaveable { mutableStateOf("") }

    RYDialog(
        modifier = Modifier.padding(horizontal = 44.dp),
        visible = uiState.addFreshRSSAccountDialogVisible,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = {
            focusManager.clearFocus()
            accountViewModel.cancelAdd()
            viewModel.hideAddFreshRSSAccountDialog()
        },
        icon = {
            if (accountUiState.isLoading) {
                BriefLoading( // Brief You; Lede (polish 8): the spinner of the current look
                    modifier = Modifier
                        .size(24.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                Icon(
                    modifier = Modifier.size(24.dp),
                    painter = painterResource(id = R.drawable.ic_freshrss),
                    contentDescription = stringResource(R.string.fresh_rss),
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.fresh_rss),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(signIn.scroll)
            ) {
                SignInProblem(signIn)
                Spacer(modifier = Modifier.height(10.dp))
                RYOutlineTextField(
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = accountUiState.isLoading,
                    value = freshRSSServerUrl,
                    onValueChange = { freshRSSServerUrl = it },
                    label = stringResource(R.string.server_url),
                    placeholder = AccountPreset.placeholder("https://demo.freshrss.org/api/greader.php"), // Brief You (Lede): the chosen service's own address
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                if (AccountPreset.hint.isNotBlank()) Text(AccountPreset.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                HttpLoginWarning(freshRSSServerUrl) // Lede (audit, 24 Dec, SEC-04)
                Spacer(modifier = Modifier.height(10.dp))
                RYOutlineTextField(
                    modifier = Modifier.fillMaxWidth(),
                    requestFocus = false,
                    readOnly = accountUiState.isLoading,
                    value = freshRSSUsername,
                    onValueChange = { freshRSSUsername = it },
                    label = stringResource(R.string.username),
                    
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                Spacer(modifier = Modifier.height(10.dp))
                RYOutlineTextField(
                    modifier = Modifier.fillMaxWidth(),
                    requestFocus = false,
                    readOnly = accountUiState.isLoading,
                    value = freshRSSPassword,
                    onValueChange = { freshRSSPassword = it },
                    isPassword = true,
                    label = stringResource(R.string.password),
                    
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Spacer(modifier = Modifier.height(10.dp))
                CertificateSelector(
                    value = freshRSSClientCertificateAlias,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    freshRSSClientCertificateAlias = it
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled = !accountUiState.isLoading
                        && freshRSSServerUrl.isNotBlank()
                        && freshRSSUsername.isNotEmpty()
                        && freshRSSPassword.isNotEmpty(),
                onClick = {
                    focusManager.clearFocus()
                    if (!freshRSSServerUrl.endsWith("/")) {
                        freshRSSServerUrl += "/"
                    }
                    signIn.start(freshRSSServerUrl) {
                        accountViewModel.addAccount(
                            Account(
                                type = AccountType.FreshRSS,
                                name = localResources.getString(R.string.fresh_rss),
                                securityKey = FreshRSSSecurityKey(
                                    serverUrl = freshRSSServerUrl,
                                    username = freshRSSUsername,
                                    password = freshRSSPassword,
                                    clientCertificateAlias = freshRSSClientCertificateAlias,
                                ).toString(),
                            )
                        ) { account, exception ->
                            if (account == null) {
                                signIn.failed(exception)
                            } else {
                                viewModel.hideAddFreshRSSAccountDialog()
                                onBack()
                                onNavigateToAccountDetails(account.id!!)
                            }
                        }
                    }
                }
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    accountViewModel.cancelAdd()
                    focusManager.clearFocus()
                    viewModel.hideAddFreshRSSAccountDialog()
                }
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
