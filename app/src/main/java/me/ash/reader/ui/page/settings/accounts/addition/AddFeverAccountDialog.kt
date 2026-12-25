@file:OptIn(ExperimentalMaterial3ExpressiveApi::class) // Brief You

package me.ash.reader.ui.page.settings.accounts.addition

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
import androidx.compose.material3.Text
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import me.ash.reader.R
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.account.security.FeverSecurityKey
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.component.base.RYOutlineTextField
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.common.RouteName
import me.ash.reader.ui.page.settings.accounts.AccountViewModel
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalResources
import me.ash.reader.brief.accounts.AccountPreset
import me.ash.reader.brief.accounts.HttpLoginWarning
import me.ash.reader.brief.accounts.SignInProblem
import me.ash.reader.brief.accounts.rememberSignIn
import me.ash.reader.brief.ui.BriefLoading

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AddFeverAccountDialog(
    onBack: () -> Unit,
    onNavigateToAccountDetails: (Int) -> Unit,
    viewModel: AdditionViewModel = hiltViewModel(),
    accountViewModel: AccountViewModel = hiltViewModel(),
) {
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    val focusManager = LocalFocusManager.current
    val uiState = viewModel.additionUiState.collectAsStateValue()
    val accountUiState = accountViewModel.accountUiState.collectAsStateValue()
    val signIn = rememberSignIn(uiState.addFeverAccountDialogVisible) // Lede (audit, 25 Dec): asks for the home network, says what went wrong

    var feverServerUrl by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(uiState.addFeverAccountDialogVisible) { if (uiState.addFeverAccountDialogVisible) feverServerUrl = AccountPreset.server } // Lede (8 Dec)
    var feverUsername by rememberSaveable { mutableStateOf("") }
    var feverPassword by rememberSaveable { mutableStateOf("") }
    var feverClientCertificateAlias by rememberSaveable { mutableStateOf("") }

    RYDialog(
        modifier = Modifier.padding(horizontal = 44.dp),
        visible = uiState.addFeverAccountDialogVisible,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = {
            focusManager.clearFocus()
            accountViewModel.cancelAdd()
            viewModel.hideAddFeverAccountDialog()
        },
        icon = {
            if (accountUiState.isLoading) {
                BriefLoading( // Brief You; Lede (polish 8): the spinner of the current look
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                Icon(
                    modifier = Modifier.size(24.dp),
                    painter = painterResource(id = R.drawable.ic_fever),
                    contentDescription = stringResource(R.string.fever),
                )
            }
        },
        title = {
            Text(
                text = AccountPreset.name.ifBlank { stringResource(R.string.fever) },
                maxLines = 2, // Lede: "Other server: Fever" was cut off
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(signIn.scroll)) {
                SignInProblem(signIn)
                Spacer(modifier = Modifier.height(10.dp))
                RYOutlineTextField(
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = accountUiState.isLoading,
                    value = feverServerUrl,
                    onValueChange = { feverServerUrl = it },
                    label = stringResource(R.string.server_url),
                    placeholder = AccountPreset.placeholder("https://demo.freshrss.org/api/fever.php"), // Brief You (Lede): the chosen service's own address
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                if (AccountPreset.hint.isNotBlank()) Text(AccountPreset.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                HttpLoginWarning(feverServerUrl) // Lede (audit, 24 Dec, SEC-04)
                Spacer(modifier = Modifier.height(10.dp))
                RYOutlineTextField(
                    modifier = Modifier.fillMaxWidth(),
                    requestFocus = false,
                    readOnly = accountUiState.isLoading,
                    value = feverUsername,
                    onValueChange = { feverUsername = it },
                    label = stringResource(R.string.username),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                Spacer(modifier = Modifier.height(10.dp))
                RYOutlineTextField(
                    modifier = Modifier.fillMaxWidth(),
                    requestFocus = false,
                    readOnly = accountUiState.isLoading,
                    value = feverPassword,
                    onValueChange = { feverPassword = it },
                    isPassword = true,
                    label = stringResource(R.string.password),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Spacer(modifier = Modifier.height(10.dp))
                CertificateSelector(
                    value = feverClientCertificateAlias,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    feverClientCertificateAlias = it
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled =
                    !accountUiState.isLoading &&
                        feverServerUrl.isNotBlank() &&
                        feverUsername.isNotEmpty() &&
                        feverPassword.isNotEmpty(),
                onClick = {
                    focusManager.clearFocus()
                    signIn.start(feverServerUrl) {
                        accountViewModel.addAccount(
                            Account(
                                type = AccountType.Fever,
                                name = AccountPreset.name.ifBlank { localResources.getString(R.string.fever) }.removePrefix("Other server: "),
                                securityKey =
                                    FeverSecurityKey(
                                            serverUrl = feverServerUrl,
                                            username = feverUsername,
                                            password = feverPassword,
                                            clientCertificateAlias = feverClientCertificateAlias,
                                        )
                                        .toString(),
                            )
                        ) { account, exception ->
                            if (account == null) {
                                signIn.failed(exception)
                            } else {
                                viewModel.hideAddFeverAccountDialog()
                                onBack()
                                onNavigateToAccountDetails(account.id!!)
                            }
                        }
                    }
                },
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    focusManager.clearFocus()
                    accountViewModel.cancelAdd()
                    viewModel.hideAddFeverAccountDialog()
                }
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
