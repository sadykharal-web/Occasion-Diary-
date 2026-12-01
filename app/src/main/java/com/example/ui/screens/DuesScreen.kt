package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import com.example.ui.icons.automirrored.rounded.Sort
import com.example.ui.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import com.example.ui.icons.rounded.AddAPhoto
import com.example.ui.icons.rounded.ArrowDownward
import com.example.ui.icons.rounded.ArrowUpward
import com.example.ui.icons.rounded.BarChart
import com.example.ui.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import com.example.ui.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import com.example.ui.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import com.example.ui.icons.rounded.Mic
import com.example.ui.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import com.example.ui.icons.rounded.PictureAsPdf
import com.example.ui.icons.rounded.ReceiptLong
import com.example.ui.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DueAccount
import com.example.data.DueAccountSummary
import com.example.data.DueTransaction
import com.example.data.DueTransactionType
import com.example.data.DuesOverallSummary
import com.example.data.DuesStorage
import com.example.drive.PdfReportGenerator
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.formatDisplayDateTime
import com.example.ui.components.formatDisplayDateTimeShort
import com.example.ui.components.formatDisplayTimeWithSeconds
import com.example.ui.components.formatNeondraAmount
import com.example.ui.components.rememberVoiceInputLauncher
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.InBadgeBgDark
import com.example.ui.theme.InBadgeBgLight
import com.example.ui.theme.InBadgeFgDark
import com.example.ui.theme.InBadgeFgLight
import com.example.ui.theme.JakartaSansFamily
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OutBadgeBgDark
import com.example.ui.theme.OutBadgeBgLight
import com.example.ui.theme.OutBadgeFgDark
import com.example.ui.theme.OutBadgeFgLight
import com.example.ui.viewmodel.DuesBalanceFilter
import com.example.ui.viewmodel.DuesSortOrder
import com.example.ui.viewmodel.DuesUiState
import java.io.File
import java.util.Locale
import kotlin.math.abs

fun filterAndSortDueAccounts(
    summaries: List<DueAccountSummary>,
    searchQuery: String,
    balanceFilter: DuesBalanceFilter,
    sortOrder: DuesSortOrder
): List<DueAccountSummary> {
    val q = searchQuery.trim()
    val filtered = summaries.filter { item ->
        val matchesBalance = when (balanceFilter) {
            DuesBalanceFilter.ALL -> true
            DuesBalanceFilter.TO_GET -> item.netBalance > 0L
            DuesBalanceFilter.TO_GIVE -> item.netBalance < 0L
            DuesBalanceFilter.SETTLED -> item.netBalance == 0L
        }
        val matchesSearch = q.isEmpty() ||
            item.account.name.contains(q, ignoreCase = true) ||
            item.account.phone.contains(q, ignoreCase = true) ||
            item.account.note.contains(q, ignoreCase = true) ||
            item.transactions.any { it.note.contains(q, ignoreCase = true) }
        matchesBalance && matchesSearch
    }

    return when (sortOrder) {
        DuesSortOrder.RECENT -> filtered.sortedByDescending { it.lastActivityMillis }
        DuesSortOrder.HIGHEST_BALANCE -> filtered.sortedWith(
            compareByDescending<DueAccountSummary> { abs(it.netBalance) }
                .thenBy { it.account.name.lowercase(Locale.ENGLISH) }
        )
        DuesSortOrder.NAME_AZ -> filtered.sortedBy { it.account.name.trim().lowercase(Locale.ENGLISH) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuesScreen(
    uiState: DuesUiState,
    onSearchQueryChange: (String) -> Unit,
    onBalanceFilterChange: (DuesBalanceFilter) -> Unit,
    onSortOrderChange: (DuesSortOrder) -> Unit,
    onSaveAccount: (accountId: String?, name: String, phone: String, note: String) -> DueAccount?,
    onDeleteAccount: (accountId: String) -> Unit,
    onSaveTransaction: (
        transactionId: String?,
        accountId: String,
        type: DueTransactionType,
        amount: Long,
        note: String,
        dateMillis: Long,
        receiptPath: String
    ) -> Unit,
    onDeleteTransaction: (transactionId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val isDark = LocalAppDarkTheme.current

    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var editingAccount by remember { mutableStateOf<DueAccount?>(null) }
    var showNewAccountDialog by remember { mutableStateOf(false) }
    var deletingAccount by remember { mutableStateOf<DueAccount?>(null) }

    var editingTxAccountId by remember { mutableStateOf<String?>(null) }
    var editingTx by remember { mutableStateOf<DueTransaction?>(null) }
    var editingTxInitialType by remember { mutableStateOf(DueTransactionType.YOU_GAVE) }
    var editingTxInitialAmount by remember { mutableStateOf<Long?>(null) }
    var editingTxInitialNote by remember { mutableStateOf("") }
    var deletingTx by remember { mutableStateOf<DueTransaction?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showAnalyticsSheet by remember { mutableStateOf(false) }
    var previewReceiptPath by remember { mutableStateOf<String?>(null) }

    val visibleAccounts = remember(
        uiState.accountSummaries,
        uiState.searchQuery,
        uiState.balanceFilter,
        uiState.sortOrder
    ) {
        filterAndSortDueAccounts(
            summaries = uiState.accountSummaries,
            searchQuery = uiState.searchQuery,
            balanceFilter = uiState.balanceFilter,
            sortOrder = uiState.sortOrder
        )
    }

    val selectedSummary = remember(uiState.accountSummaries, selectedAccountId) {
        selectedAccountId?.let { id -> uiState.accountSummaries.firstOrNull { it.account.id == id } }
    }

    if (showNewAccountDialog || editingAccount != null) {
        DueAccountEditorDialog(
            initial = editingAccount,
            onDismiss = {
                showNewAccountDialog = false
                editingAccount = null
            },
            onConfirm = { name, phone, note ->
                val saved = onSaveAccount(editingAccount?.id, name, phone, note)
                showNewAccountDialog = false
                editingAccount = null
                if (saved != null && selectedAccountId == null) {
                    selectedAccountId = saved.id
                }
            }
        )
    }

    deletingAccount?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingAccount = null },
            title = {
                Text(
                    lang.pick("Delete Account?", "کھاتہ حذف کریں؟", "खाता हटाएँ?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    lang.pick(
                        en = "Delete \"${target.name}\" and all its transactions from Dues Khata?",
                        ur = "کیا آپ واقعی \"${target.name}\" اور اس کی تمام لین دین حذف کرنا چاہتے ہیں؟",
                        hi = "क्या आप वाकई \"${target.name}\" और इसके सभी लेन-देन ड्यूज़ खाता से हटाना चाहते हैं?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAccount(target.id)
                        if (selectedAccountId == target.id) {
                            selectedAccountId = null
                        }
                        deletingAccount = null
                    }
                ) {
                    Text(
                        lang.pick("Delete", "حذف کریں", "हटाएँ"),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingAccount = null }) {
                    Text(lang.pick("Cancel", "منسوخ", "रद्द करें"))
                }
            }
        )
    }

    deletingTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { deletingTx = null },
            title = {
                Text(
                    lang.pick("Delete Entry?", "اینٹری حذف کریں؟", "एंट्री हटाएँ?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    lang.pick(
                        en = "Delete this entry of ${formatNeondraAmount(tx.amount)}?",
                        ur = "کیا آپ ${formatNeondraAmount(tx.amount)} کی یہ اینٹری حذف کرنا چاہتے ہیں؟",
                        hi = "क्या आप ${formatNeondraAmount(tx.amount)} की यह एंट्री हटाना चाहते हैं?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(tx.id)
                        deletingTx = null
                    }
                ) {
                    Text(
                        lang.pick("Delete", "حذف کریں", "हटाएँ"),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTx = null }) {
                    Text(lang.pick("Cancel", "منسوخ", "रद्द करें"))
                }
            }
        )
    }

    editingTxAccountId?.let { accId ->
        val accountName = uiState.accountSummaries.firstOrNull { it.account.id == accId }?.account?.name.orEmpty()
        DueTransactionEditorDialog(
            accountName = accountName,
            initial = editingTx,
            initialType = editingTx?.type ?: editingTxInitialType,
            initialAmount = editingTx?.amount ?: editingTxInitialAmount,
            initialNote = editingTx?.note ?: editingTxInitialNote,
            onDismiss = {
                editingTxAccountId = null
                editingTx = null
                editingTxInitialAmount = null
                editingTxInitialNote = ""
            },
            onSave = { type, amount, note, dateMillis, receiptPath, keepOpenForNext ->
                onSaveTransaction(editingTx?.id, accId, type, amount, note, dateMillis, receiptPath)
                if (!keepOpenForNext) {
                    editingTxAccountId = null
                    editingTx = null
                    editingTxInitialAmount = null
                    editingTxInitialNote = ""
                }
            }
        )
    }

    if (showAnalyticsSheet) {
        DuesAnalyticsBottomSheet(
            overallSummary = uiState.overallSummary,
            accountSummaries = uiState.accountSummaries,
            onDismiss = { showAnalyticsSheet = false }
        )
    }

    previewReceiptPath?.let { imgPath ->
        ReceiptPhotoViewerDialog(
            receiptPath = imgPath,
            onDismiss = { previewReceiptPath = null }
        )
    }

    if (selectedSummary != null) {
        DueAccountDetailSheet(
            summary = selectedSummary,
            isDark = isDark,
            onDismiss = { selectedAccountId = null },
            onAddTransaction = { type ->
                editingTx = null
                editingTxInitialType = type
                editingTxInitialAmount = null
                editingTxInitialNote = ""
                editingTxAccountId = selectedSummary.account.id
            },
            onSettleBalance = {
                val bal = selectedSummary.netBalance
                if (bal != 0L) {
                    editingTx = null
                    editingTxInitialType = if (bal > 0L) DueTransactionType.YOU_GOT else DueTransactionType.YOU_GAVE
                    editingTxInitialAmount = abs(bal)
                    editingTxInitialNote = lang.pick("Settled", "حساب برابر", "हिसाब बराबर")
                    editingTxAccountId = selectedSummary.account.id
                }
            },
            onEditTransaction = { tx ->
                editingTx = tx
                editingTxInitialType = tx.type
                editingTxInitialAmount = tx.amount
                editingTxInitialNote = tx.note
                editingTxAccountId = selectedSummary.account.id
            },
            onDeleteTransaction = { tx -> deletingTx = tx },
            onViewReceipt = { path -> previewReceiptPath = path },
            onEditAccount = { editingAccount = selectedSummary.account },
            onDeleteAccount = { deletingAccount = selectedSummary.account },
            onShareText = { PdfReportGenerator.shareDuesAccountTextSummary(context, selectedSummary) },
            onSharePdf = { PdfReportGenerator.shareDuesAccountPdf(context, selectedSummary) }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewAccountDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("dues_add_account_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = lang.pick("Add Khata Account", "نیا کھاتہ", "नया खाता")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .testTag("dues_lazy_column"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "dues_hero") {
                    DuesHeroCard(
                        summary = uiState.overallSummary,
                        isDark = isDark
                    )
                }

                item(key = "dues_quick_action") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showNewAccountDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dues_new_account_button")
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = lang.pick("New Account", "نیا کھاتہ", "नया खाता"),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (uiState.accountSummaries.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    val firstAcc = visibleAccounts.firstOrNull() ?: uiState.accountSummaries.first()
                                    editingTx = null
                                    editingTxInitialType = DueTransactionType.YOU_GAVE
                                    editingTxInitialAmount = null
                                    editingTxInitialNote = ""
                                    editingTxAccountId = firstAcc.account.id
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dues_quick_entry_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = lang.pick("Add Entry", "لین دین", "एंट्री जोड़ें"),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { showAnalyticsSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dues_analytics_button")
                            ) {
                                Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.analyticsCharts,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                item(key = "dues_search") {
                    val launchVoiceSearch = rememberVoiceInputLauncher(
                        prompt = strings.voiceInputHint,
                        onResult = onSearchQueryChange
                    )
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                lang.pick(
                                    en = "Search name, phone, address, or note...",
                                    ur = "نام، فون، ایڈریس یا نوٹ تلاش کریں...",
                                    hi = "नाम, फ़ोन, पता या नोट खोजें..."
                                )
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                                IconButton(
                                    onClick = launchVoiceSearch,
                                    modifier = Modifier.testTag("dues_voice_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = strings.voiceInputHint,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dues_search_input")
                    )
                }

                item(key = "dues_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val filters = listOf(
                            DuesBalanceFilter.ALL to lang.pick("All", "سب", "सभी"),
                            DuesBalanceFilter.TO_GET to lang.pick("You'll Get", "لینا ہے", "लेना है"),
                            DuesBalanceFilter.TO_GIVE to lang.pick("You'll Give", "دینا ہے", "देना है"),
                            DuesBalanceFilter.SETTLED to lang.pick("Settled", "برابر", "बराबर")
                        )
                        filters.forEach { (filter, label) ->
                            FilterChip(
                                selected = uiState.balanceFilter == filter,
                                onClick = { onBalanceFilterChange(filter) },
                                label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.testTag("dues_filter_${filter.name.lowercase(Locale.ENGLISH)}")
                            )
                        }

                        Box {
                            AssistChip(
                                onClick = { showSortMenu = true },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    val sortLabel = when (uiState.sortOrder) {
                                        DuesSortOrder.RECENT -> lang.pick("Recent", "تازہ", "ताज़ा")
                                        DuesSortOrder.HIGHEST_BALANCE -> lang.pick("Highest", "زیادہ رقم", "सबसे अधिक")
                                        DuesSortOrder.NAME_AZ -> lang.pick("Name", "نام", "नाम")
                                    }
                                    Text("${strings.sortPrefix}: $sortLabel", fontWeight = FontWeight.SemiBold)
                                },
                                modifier = Modifier.testTag("dues_sort_button")
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                DuesSortOrder.entries.forEach { option ->
                                    val label = when (option) {
                                        DuesSortOrder.RECENT -> lang.pick("Most Recent", "تازہ ترین", "सबसे ताज़ा")
                                        DuesSortOrder.HIGHEST_BALANCE -> lang.pick("Highest Balance", "زیادہ بیلنس", "सबसे अधिक बैलेंस")
                                        DuesSortOrder.NAME_AZ -> lang.pick("Name (A-Z)", "نام (A-Z)", "नाम (A-Z)")
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                fontWeight = if (option == uiState.sortOrder) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = if (option == uiState.sortOrder) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            onSortOrderChange(option)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (visibleAccounts.isEmpty()) {
                    item(key = "dues_empty") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ReceiptLong,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (uiState.accountSummaries.isEmpty()) {
                                        lang.pick(
                                            en = "Your Separate Dues Khata is Empty",
                                            ur = "الگ ڈیوز کھاتہ خالی ہے",
                                            hi = "आपका अलग ड्यूज़ खाता खाली है"
                                        )
                                    } else {
                                        lang.pick(
                                            en = "No matching accounts found",
                                            ur = "کوئی کھاتہ نہیں ملا",
                                            hi = "कोई मिलता खाता नहीं मिला"
                                        )
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = lang.pick(
                                        en = "Completely separate from Events, Families, and World. Add a person or shop to track personal dues and repayments.",
                                        ur = "یہ کھاتہ ایونٹس، فیملیز اور ورلڈ سے بالکل الگ ہے۔ ذاتی لین دین اور ادھار کا حساب رکھنے کے لیے نیا کھاتہ شامل کریں۔",
                                        hi = "यह इवेंट्स, परिवार और वर्ल्ड से बिल्कुल अलग है। व्यक्तिगत उधार और भुगतान का हिसाब रखने के लिए व्यक्ति या दुकान जोड़ें।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (uiState.accountSummaries.isEmpty()) {
                                    Button(
                                        onClick = { showNewAccountDialog = true },
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(lang.pick("Create First Account", "پہلا کھاتہ بنائیں", "पहला खाता बनाएँ"))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = visibleAccounts,
                        key = { "due_acc_${it.account.id}" }
                    ) { item ->
                        DueAccountCard(
                            summary = item,
                            isDark = isDark,
                            onClick = { selectedAccountId = item.account.id },
                            onQuickGave = {
                                editingTx = null
                                editingTxInitialType = DueTransactionType.YOU_GAVE
                                editingTxInitialAmount = null
                                editingTxInitialNote = ""
                                editingTxAccountId = item.account.id
                            },
                            onQuickGot = {
                                editingTx = null
                                editingTxInitialType = DueTransactionType.YOU_GOT
                                editingTxInitialAmount = null
                                editingTxInitialNote = ""
                                editingTxAccountId = item.account.id
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuesHeroCard(
    summary: DuesOverallSummary,
    isDark: Boolean
) {
    val lang = LocalAppLanguage.current
    val gradient = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color(0xFF0A2E3D), Color(0xFF0F4C5C), Color(0xFF134E4A))
        } else {
            listOf(Color(0xFF0F766E), Color(0xFF0E7490), Color(0xFF1D4ED8))
        }
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = lang.pick("Dues Khata • Net Balance", "ڈیوز کھاتہ (خالص بیلنس)", "ड्यूज़ खाता • शुद्ध बैलेंस"),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = buildString {
                            if (summary.netBalance > 0L) append("+")
                            else if (summary.netBalance < 0L) append("-")
                            append(formatNeondraAmount(abs(summary.netBalance)))
                        },
                        fontFamily = JakartaSansFamily,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = lang.pick("Separate Khata", "الگ کھاتہ", "अलग खाता"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = lang.pick("You'll Get", "لینا ہے (Receivable)", "लेना है"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF99F6E4)
                        )
                        Text(
                            text = formatNeondraAmount(summary.totalToGet),
                            fontFamily = JakartaSansFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = lang.pick("You'll Give", "دینا ہے (Payable)", "देना है"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFECDD3)
                        )
                        Text(
                            text = formatNeondraAmount(summary.totalToGive),
                            fontFamily = JakartaSansFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Text(
                text = lang.pick(
                    en = "${summary.accountsCount} Accounts • ${summary.transactionsCount} Entries • ${summary.settledCount} Settled",
                    ur = "${summary.accountsCount} کھاتے • ${summary.transactionsCount} اینٹریاں • ${summary.settledCount} برابر",
                    hi = "${summary.accountsCount} खाते • ${summary.transactionsCount} एंट्रियाँ • ${summary.settledCount} बराबर"
                ),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
private fun DueAccountCard(
    summary: DueAccountSummary,
    isDark: Boolean,
    onClick: () -> Unit,
    onQuickGave: () -> Unit,
    onQuickGot: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val account = summary.account
    val isToGet = summary.netBalance > 0L
    val isToGive = summary.netBalance < 0L
    val statusBg = when {
        isToGet -> if (isDark) InBadgeBgDark else InBadgeBgLight
        isToGive -> if (isDark) OutBadgeBgDark else OutBadgeBgLight
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val statusFg = when {
        isToGet -> if (isDark) InBadgeFgDark else InBadgeFgLight
        isToGive -> if (isDark) OutBadgeFgDark else OutBadgeFgLight
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("due_account_card_${account.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = account.name.trim().take(1).uppercase(Locale.ENGLISH).ifEmpty { "?" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildList {
                        if (account.phone.isNotBlank()) add(account.phone)
                        if (account.note.isNotBlank()) add(account.note)
                        add(
                            lang.pick(
                                en = "${summary.transactions.size} entries",
                                ur = "${summary.transactions.size} اینٹریاں",
                                hi = "${summary.transactions.size} एंट्रियाँ"
                            )
                        )
                    }.joinToString(" • ")
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summary.lastActivityMillis > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = formatDisplayDateTimeShort(summary.lastActivityMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, statusFg.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = when {
                                isToGet -> lang.pick("You'll Get", "لینا ہے", "लेना है")
                                isToGive -> lang.pick("You'll Give", "دینا ہے", "देना है")
                                else -> lang.pick("Settled", "برابر", "बराबर")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatNeondraAmount(abs(summary.netBalance)),
                            fontFamily = JakartaSansFamily,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusFg
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onQuickGave,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = if (isDark) InBadgeFgDark else InBadgeFgLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lang.pick("Gave (+)", "دیا (+)", "दिया (+)"),
                        color = if (isDark) InBadgeFgDark else InBadgeFgLight,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onQuickGot,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = if (isDark) OutBadgeFgDark else OutBadgeFgLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lang.pick("Got (-)", "لیا (-)", "लिया (-)"),
                        color = if (isDark) OutBadgeFgDark else OutBadgeFgLight,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueAccountDetailSheet(
    summary: DueAccountSummary,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onAddTransaction: (DueTransactionType) -> Unit,
    onSettleBalance: () -> Unit,
    onEditTransaction: (DueTransaction) -> Unit,
    onDeleteTransaction: (DueTransaction) -> Unit,
    onViewReceipt: (String) -> Unit,
    onEditAccount: () -> Unit,
    onDeleteAccount: () -> Unit,
    onShareText: () -> Unit,
    onSharePdf: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val account = summary.account
    val inFg = if (isDark) InBadgeFgDark else InBadgeFgLight
    val outFg = if (isDark) OutBadgeFgDark else OutBadgeFgLight

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val meta = buildList {
                        if (account.phone.isNotBlank()) add(account.phone)
                        if (account.note.isNotBlank()) add(account.note)
                    }.joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onShareText) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share Summary")
                    }
                    IconButton(onClick = onSharePdf) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF")
                    }
                    IconButton(onClick = onEditAccount) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Account")
                    }
                    IconButton(onClick = onDeleteAccount) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete Account",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = lang.pick("Total Gave", "کل دیا", "कुल दिया"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatNeondraAmount(summary.totalGave),
                            fontFamily = JakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            color = inFg
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = lang.pick("Total Got", "کل لیا", "कुल लिया"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatNeondraAmount(summary.totalGot),
                            fontFamily = JakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            color = outFg
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = when {
                                summary.netBalance > 0L -> lang.pick("You'll Get", "لینا ہے", "लेना है")
                                summary.netBalance < 0L -> lang.pick("You'll Give", "دینا ہے", "देना है")
                                else -> lang.pick("Settled", "برابر", "बराबर")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatNeondraAmount(abs(summary.netBalance)),
                            fontFamily = JakartaSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                summary.netBalance > 0L -> inFg
                                summary.netBalance < 0L -> outFg
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAddTransaction(DueTransactionType.YOU_GAVE) },
                    colors = ButtonDefaults.buttonColors(containerColor = inFg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lang.pick("You Gave", "دیا (لینا ہے)", "दिया (लेना है)"), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { onAddTransaction(DueTransactionType.YOU_GOT) },
                    colors = ButtonDefaults.buttonColors(containerColor = outFg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lang.pick("You Got", "لیا (دینا ہے)", "लिया (देना है)"), fontWeight = FontWeight.Bold)
                }
            }

            if (summary.netBalance != 0L) {
                OutlinedButton(
                    onClick = onSettleBalance,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lang.pick(
                            en = "Settle Balance (${formatNeondraAmount(abs(summary.netBalance))})",
                            ur = "حساب برابر کریں (${formatNeondraAmount(abs(summary.netBalance))})",
                            hi = "हिसाब बराबर करें (${formatNeondraAmount(abs(summary.netBalance))})"
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            if (summary.transactions.isEmpty()) {
                Text(
                    text = lang.pick(
                        en = "No transactions recorded yet.",
                        ur = "ابھی کوئی لین دین درج نہیں ہے",
                        hi = "अभी कोई लेन-देन दर्ज नहीं है।"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = summary.transactions,
                        key = { "due_tx_${it.id}" }
                    ) { tx ->
                        val isGave = tx.type == DueTransactionType.YOU_GAVE
                        val txColor = if (isGave) inFg else outFg
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (isGave) {
                                            lang.pick("You Gave", "آپ نے دیے", "आपने दिए")
                                        } else {
                                            lang.pick("You Got", "آپ نے لیے", "आपने लिए")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = txColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (tx.note.isNotBlank()) {
                                        Text(
                                            text = tx.note,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    val txAutoTimeMillis = tx.createdAtMillis.takeIf { it > 0L } ?: tx.dateMillis
                                    Text(
                                        text = "${formatDisplayDate(tx.dateMillis)} • ${formatDisplayTimeWithSeconds(txAutoTimeMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (tx.receiptPath.isNotBlank() && File(tx.receiptPath).exists()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .clickable { onViewReceipt(tx.receiptPath) }
                                                .testTag("dues_tx_receipt_badge_${tx.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Image,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = lang.pick("View Receipt", "رسید دیکھیں", "रसीद देखें"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${if (isGave) "+" else "-"}${formatNeondraAmount(tx.amount)}",
                                        fontFamily = JakartaSansFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = txColor
                                    )
                                    IconButton(onClick = { onEditTransaction(tx) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Entry", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteTransaction(tx) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete Entry",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun queryPhoneContactFromUri(context: Context, uri: Uri): Pair<String, String>? {
    val resolver = context.contentResolver
    runCatching {
        resolver.query(
            uri,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val displayName = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                val number = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
                if (number.isNotEmpty() || displayName.isNotEmpty()) {
                    return displayName to number
                }
            }
        }
    }
    return null
}

@Composable
private fun DueAccountEditorDialog(
    initial: DueAccount?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String, note: String) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var showError by remember { mutableStateOf(false) }

    val launchVoiceName = rememberVoiceInputLauncher(prompt = strings.voiceInputHint) { spoken ->
        name = spoken
        showError = false
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val pickedUri = result.data?.data ?: return@rememberLauncherForActivityResult
        val contact = queryPhoneContactFromUri(context, pickedUri)
        if (contact == null || (contact.first.isBlank() && contact.second.isBlank())) {
            Toast.makeText(
                context,
                lang.pick(
                    en = "No phone number found for selected contact",
                    ur = "منتخب کنٹیکٹ میں نمبر نہیں ملا",
                    hi = "चुने गए संपर्क में फ़ोन नंबर नहीं मिला"
                ),
                Toast.LENGTH_SHORT
            ).show()
            return@rememberLauncherForActivityResult
        }
        val (pickedName, pickedPhone) = contact
        if (pickedPhone.isNotBlank()) {
            phone = pickedPhone.replace(Regex("\\s+"), " ").trim()
        }
        if (name.isBlank() && pickedName.isNotBlank()) {
            name = pickedName
            showError = false
        }
    }

    val launchPhonebookPicker = {
        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        try {
            contactPickerLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                lang.pick(
                    en = "Contacts app not available on this device",
                    ur = "فون بک ایپ دستیاب نہیں ہے",
                    hi = "इस डिवाइस पर कॉन्टैक्ट्स ऐप उपलब्ध नहीं है"
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    lang.pick("New Dues Account", "نیا ڈیوز کھاتہ", "नया ड्यूज़ खाता")
                } else {
                    lang.pick("Edit Account", "کھاتہ ترمیم کریں", "खाता संपादित करें")
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        showError = false
                    },
                    label = { Text(lang.pick("Person / Shop Name *", "نام *", "व्यक्ति / दुकान का नाम *")) },
                    trailingIcon = {
                        IconButton(onClick = launchVoiceName) {
                            Icon(Icons.Rounded.Mic, contentDescription = strings.voiceInputHint)
                        }
                    },
                    isError = showError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dues_account_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(lang.pick("Phone (Optional)", "فون نمبر (اختیاری)", "फ़ोन नंबर (वैकल्पिक)")) },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = launchPhonebookPicker,
                            modifier = Modifier.testTag("dues_phone_field_contacts_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contacts,
                                contentDescription = lang.pick("Contact from Phonebook", "فون بک سے کنٹیکٹ", "फ़ोनबुक से संपर्क"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dues_account_phone_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(lang.pick("Address (Optional)", "ایڈریس (اختیاری)", "पता (वैकल्पिक)")) },
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dues_account_address_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.trim().isEmpty()) {
                        showError = true
                    } else {
                        onConfirm(name, phone, note)
                    }
                },
                modifier = Modifier.testTag("dues_save_account_button")
            ) {
                Text(lang.pick("Save", "محفوظ کریں", "सेव करें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(lang.pick("Cancel", "منسوخ", "रद्द करें"))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueTransactionEditorDialog(
    accountName: String,
    initial: DueTransaction?,
    initialType: DueTransactionType,
    initialAmount: Long?,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (
        type: DueTransactionType,
        amount: Long,
        note: String,
        dateMillis: Long,
        receiptPath: String,
        keepOpenForNext: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var type by remember { mutableStateOf(initialType) }
    var amountText by remember { mutableStateOf(initialAmount?.takeIf { it > 0L }?.toString().orEmpty()) }
    var note by remember { mutableStateOf(initialNote) }
    var dateMillis by remember { mutableLongStateOf(initial?.dateMillis ?: System.currentTimeMillis()) }
    var receiptPath by remember(initial?.id) { mutableStateOf(initial?.receiptPath.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAmountError by remember { mutableStateOf(false) }
    var showReceiptPreview by remember { mutableStateOf(false) }

    val launchVoiceNote = rememberVoiceInputLauncher(prompt = strings.voiceInputHint) { spoken ->
        note = spoken
    }

    val pickReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = DuesStorage.saveReceiptPhoto(context, uri)
            if (savedPath != null) {
                receiptPath = savedPath
            } else {
                Toast.makeText(
                    context,
                    lang.pick("Could not attach receipt photo", "رسید محفوظ نہیں ہو سکی", "रसीद की फोटो नहीं जुड़ सकी"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val receiptBitmap = remember(receiptPath) {
        if (receiptPath.isNotBlank() && File(receiptPath).exists()) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeFile(receiptPath, opts)?.asImageBitmap()
            }.getOrNull()
        } else {
            null
        }
    }

    if (showReceiptPreview && receiptPath.isNotBlank()) {
        ReceiptPhotoViewerDialog(
            receiptPath = receiptPath,
            onDismiss = { showReceiptPreview = false }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDayStartToUtcPickerMillis(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utc ->
                            dateMillis = utcPickerMillisToLocalDayStart(utc)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(lang.pick("OK", "منتخب کریں", "ठीक है"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(lang.pick("Cancel", "منسوخ", "रद्द करें"))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (initial == null) {
                        lang.pick("New Dues Entry", "نئی لین دین", "नई ड्यूज़ एंट्री")
                    } else {
                        lang.pick("Edit Entry", "اینٹری ترمیم کریں", "एंट्री संपादित करें")
                    },
                    fontWeight = FontWeight.Bold
                )
                if (accountName.isNotBlank()) {
                    Text(
                        text = accountName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = type == DueTransactionType.YOU_GAVE,
                        onClick = { type = DueTransactionType.YOU_GAVE },
                        label = {
                            Text(lang.pick("You Gave (+)", "دیا (+)", "दिया (+)"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = type == DueTransactionType.YOU_GOT,
                        onClick = { type = DueTransactionType.YOU_GOT },
                        label = {
                            Text(lang.pick("You Got (-)", "لیا (-)", "लिया (-)"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter(Char::isDigit)
                        showAmountError = false
                    },
                    label = { Text(lang.pick("Amount *", "رقم *", "राशि *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showAmountError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dues_tx_amount_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(lang.pick("Details / Note", "تفصیل / نوٹ", "विवरण / नोट")) },
                    trailingIcon = {
                        IconButton(onClick = launchVoiceNote) {
                            Icon(Icons.Rounded.Mic, contentDescription = strings.voiceInputHint)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val autoSavedMillis = remember(initial?.id) {
                    initial?.createdAtMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(formatDisplayDate(dateMillis))
                }

                // Zero-permission Photo Picker for Receipt Attachment
                if (receiptBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showReceiptPreview = true }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                bitmap = receiptBitmap,
                                contentDescription = lang.pick("Attached Receipt", "منسلک رسید", "संलग्न रसीद"),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = lang.pick(
                                    en = "Receipt attached (Tap to view)",
                                    ur = "رسید منسلک ہے (دیکھنے کے لیے ٹیپ کریں)",
                                    hi = "रसीद संलग्न है (देखने के लिए टैप करें)"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { receiptPath = "" },
                                modifier = Modifier.testTag("dues_remove_receipt_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = lang.pick("Remove Receipt", "رسید ہٹائیں", "रसीद हटाएँ")
                                )
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            pickReceiptLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dues_attach_receipt_button")
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            lang.pick(
                                en = "Attach Receipt Photo (Optional)",
                                ur = "رسید کی تصویر منسلک کریں (اختیاری)",
                                hi = "रसीद की फ़ोटो जोड़ें (वैकल्पिक)"
                            )
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dues_tx_auto_save_datetime")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (initial != null && initial.createdAtMillis > 0L) {
                                formatDisplayDateTime(autoSavedMillis)
                            } else {
                                formatDisplayDateTimeShort(autoSavedMillis)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (initial == null) {
                    TextButton(
                        onClick = {
                            val amt = amountText.toLongOrNull() ?: 0L
                            if (amt <= 0L) {
                                showAmountError = true
                            } else {
                                onSave(type, amt, note, dateMillis, receiptPath, true)
                                amountText = ""
                                note = ""
                                receiptPath = ""
                            }
                        }
                    ) {
                        Text(lang.pick("Save & Next", "محفوظ + اگلی", "सेव + अगली"))
                    }
                }
                TextButton(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (amt <= 0L) {
                            showAmountError = true
                        } else {
                            onSave(type, amt, note, dateMillis, receiptPath, false)
                        }
                    },
                    modifier = Modifier.testTag("dues_save_tx_button")
                ) {
                    Text(lang.pick("Save", "محفوظ کریں", "सेव करें"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(lang.pick("Cancel", "منسوخ", "रद्द करें"))
            }
        }
    )
}

@Composable
private fun ReceiptPhotoViewerDialog(
    receiptPath: String,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val fullBitmap = remember(receiptPath) {
        runCatching { BitmapFactory.decodeFile(receiptPath)?.asImageBitmap() }.getOrNull()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.94f),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap,
                        contentDescription = lang.pick("Receipt Photo", "رسید کی تصویر", "रसीद की फ़ोटो"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .align(Alignment.Center)
                    )
                } else {
                    Text(
                        text = lang.pick("Receipt image not found", "تصویر دستیاب نہیں ہے", "रसीद की फ़ोटो नहीं मिली"),
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = lang.pick("Close", "بند کریں", "बंद करें"),
                        tint = Color.White
                    )
                }
            }
        }
    }
}
