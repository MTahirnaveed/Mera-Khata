package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.api.SmartEntryResult
import com.example.data.model.Customer
import com.example.data.model.Invoice
import com.example.data.model.Product
import com.example.data.model.Transaction
import com.example.ui.viewmodel.ChatMessage
import com.example.ui.viewmodel.InvoiceItemItem
import com.example.ui.viewmodel.KhataViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeraKhataApp(viewModel: KhataViewModel) {
    val context = LocalContext.current
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val selectedCustomer by viewModel.selectedCustomer.collectAsStateWithLifecycle()

    // Dialog control states
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showAddProductDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "MeraKhata • میرا کھاتا",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "Smart Ledger for South Asia",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            Toast.makeText(context, "MeraKhata Local Database is Synced Securely (Offline Mode Active)", Toast.LENGTH_LONG).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudQueue,
                            contentDescription = "Sync Status",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                listOf(
                    Triple("LEDGER", "کھاتا", Icons.Default.MenuBook),
                    Triple("INVENTORY", "اسٹاک", Icons.Default.Inventory),
                    Triple("BILLING", "بل میکر", Icons.Default.Receipt),
                    Triple("REPORTS", "رپورٹس", Icons.Default.Assessment),
                    Triple("AI_SUPPORT", "میرا اے آئی", Icons.Default.Psychology)
                ).forEach { (tabId, label, icon) ->
                    NavigationBarItem(
                        selected = activeTab == tabId && selectedCustomer == null,
                        onClick = {
                            viewModel.selectCustomer(null)
                            viewModel.setActiveTab(tabId)
                        },
                        icon = { Icon(imageVector = icon, contentDescription = label) },
                        label = { Text(text = label, fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (selectedCustomer != null) {
                // If a customer is selected, show their detailed ledger ledger
                CustomerKhataDetailScreen(
                    customer = selectedCustomer!!,
                    viewModel = viewModel,
                    onBack = { viewModel.selectCustomer(null) }
                )
            } else {
                when (activeTab) {
                    "LEDGER" -> LedgerDashboardTab(
                        viewModel = viewModel,
                        onAddCustomerClick = { showAddCustomerDialog = true }
                    )
                    "INVENTORY" -> InventoryTab(
                        viewModel = viewModel,
                        onAddProductClick = { showAddProductDialog = true }
                    )
                    "BILLING" -> BillingTab(
                        viewModel = viewModel
                    )
                    "REPORTS" -> ReportsTab(
                        viewModel = viewModel
                    )
                    "AI_SUPPORT" -> AiSupportTab(
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    // Modal dialogs
    if (showAddCustomerDialog) {
        AddCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onConfirm = { name, phone, address, limit ->
                viewModel.addCustomer(name, phone, address, limit)
                showAddCustomerDialog = false
                Toast.makeText(context, "گاہک کا کھاتا بنا دیا گیا", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showAddProductDialog) {
        AddProductDialog(
            onDismiss = { showAddProductDialog = false },
            onConfirm = { name, barcode, purchase, sale, stock, expiry, supplier ->
                viewModel.addProduct(name, barcode, purchase, sale, stock, expiry, supplier)
                showAddProductDialog = false
                Toast.makeText(context, "پروڈکٹ اسٹاک میں شامل کر دی گئی", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// ==================== TABS & SCREENS ====================

@Composable
fun LedgerDashboardTab(
    viewModel: KhataViewModel,
    onAddCustomerClick: () -> Unit
) {
    val customers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    val totalUdhaarGiven = transactions.filter { it.type == "UDHAAR" }.sumOf { it.amount }
    val totalPaymentReceived = transactions.filter { it.type == "PAYMENT" }.sumOf { it.amount }
    val totalPendingReceivables = remember(customers) {
        customers.filter { it.balance > 0 }.sumOf { it.balance }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Business Metrics Overview Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "کل ادھار دیا", fontSize = 12.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                    Text(
                        text = "Rs. ${String.format("%,.0f", totalPendingReceivables)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD32F2F)
                    )
                    Text(text = "Receivables (بقایا)", fontSize = 10.sp, color = Color(0xFFC62828).copy(alpha = 0.8f))
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "کل وصولی آج", fontSize = 12.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                    Text(
                        text = "Rs. ${String.format("%,.0f", totalPaymentReceived)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32)
                    )
                    Text(text = "Received (ملی رقم)", fontSize = 10.sp, color = Color(0xFF2E7D32).copy(alpha = 0.8f))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Bar & Add Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("گاہک کا نام تلاش کریں...", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "تلاش") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Button(
                onClick = onAddCustomerClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .testTag("add_customer_btn")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("گاہک (+)", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "گاہک کا کھاتا شیٹ (Customer Accounts)",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Customer Accounts Ledger list
        if (customers.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SupervisorAccount,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.Gray.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ابھی کوئی کھاتا نہیں ہے\nگاہک شامل کرنے کے لیے بٹن دبائیں۔",
                        textAlign = TextAlign.Center,
                        color = Color.Gray
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(customers) { customer ->
                    CustomerLedgerItemCard(
                        customer = customer,
                        onClick = { viewModel.selectCustomer(customer) }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerLedgerItemCard(
    customer: Customer,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Letter avatar
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = customer.name.firstOrNull()?.toString()?.uppercase() ?: "G",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "موبائل: ${customer.phone}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            // Balance showing color coding (Debt in Red, Payments/Credits in Green)
            Column(horizontalAlignment = Alignment.End) {
                val absBalance = Math.abs(customer.balance)
                val isDebtValue = customer.balance >= 0
                val labelUrdu = if (isDebtValue) "ادھار دیا (باقی)" else "ایڈوانس ملی"
                val color = if (isDebtValue && customer.balance > 0) Color(0xFFD32F2F) else if (customer.balance < 0) Color(0xFF2E7D32) else Color.Gray

                Text(
                    text = labelUrdu,
                    fontSize = 10.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Rs. ${String.format("%,.0f", absBalance)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = color
                )
            }
        }
    }
}

// ==================== CUSTOMER DETAILED KHATA LEDGER ====================

@Composable
fun CustomerKhataDetailScreen(
    customer: Customer,
    viewModel: KhataViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val transactions by viewModel.selectedCustomerTransactions.collectAsStateWithLifecycle()
    var showAddTxDialog by remember { mutableStateOf(false) }
    var selectedTxType by remember { mutableStateOf("UDHAAR") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Customer Profile Header Info Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .padding(16.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "پیچھے",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = customer.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}"))
                            context.startActivity(intent)
                        }
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = "کال کریں", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val limitInfo = "کریڈٹ لمٹ: Rs. ${String.format("%,.0f", customer.creditLimit)}"
                        Text(text = customer.address.ifBlank { "ایڈریس درج نہیں ہے" }, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        Text(text = limitInfo, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    }
                    // Current Summary balance
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = if (customer.balance >= 0) "کل بقیہ ادھار رقم" else "پیشگی رقم (ایڈوانس)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Rs. ${String.format("%,.0f", Math.abs(customer.balance))}",
                            color = if (customer.balance > 0) Color(0xFFFFCDD2) else Color(0xFFC8E6C9),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Actions: WhatsApp Reminders & Payments Links
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Send WhatsApp button
                    Button(
                        onClick = {
                            val message = "السلام علیکم ${customer.name} صاحب! آپ کا 'میرا کھاتا' پر بقایا واجب الادا رقم Rs. ${String.format("%,.0f", customer.balance)} ہے۔ مہربانی فرما کر جلد ادائیگی کریں۔ شکریہ۔"
                            try {
                                val url = "https://api.whatsapp.com/send?phone=${customer.phone}&text=${Uri.encode(message)}"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "واٹس ایپ موبائل میں موجود نہیں ہے۔", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("واٹس ایپ ریمائنڈر", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    // Native payment links
                    Button(
                        onClick = {
                            val msg = "MeraKhata Instant Payment Link:\nEasyPaisa / JazzCash payment for ${customer.name}:\nAmount: Rs. ${customer.balance}\nPlease send on: 0312-XXXXXXX\nRef: MK-${customer.id}"
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, msg)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "پیمنٹ لنک بھیجیں"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ادائیگی لنک شیئر", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // History list of ledger
        Text(
            text = "لین دین کی تاریخ (Ledger Statement)",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
        )

        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.TextSnippet,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.Gray.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ابھی تک اس گاہک کا کوئی لین دین ریکارڈ نہیں کیا گیا۔\nنیچے دیے گئے سرخ یا سبز بٹن کو دبائیں۔",
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transactions) { tx ->
                    TransactionItemRow(tx = tx, onDelete = {
                        viewModel.deleteTransaction(tx)
                        Toast.makeText(context, "لین دین حذف کر دیا گیا", Toast.LENGTH_SHORT).show()
                    })
                }
            }
        }

        // Bottom Action buttons (Udhaar Diya / Payment Mili)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    selectedTxType = "UDHAAR"
                    showAddTxDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.RemoveCircleOutline, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Rs. ادھار دیا (Gave)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Button(
                onClick = {
                    selectedTxType = "PAYMENT"
                    showAddTxDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Rs. وصولی ملی (Got)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }

    if (showAddTxDialog) {
        AddTransactionDialog(
            type = selectedTxType,
            onDismiss = { showAddTxDialog = false },
            onConfirm = { amount, note ->
                viewModel.addTransaction(customer.id, amount, selectedTxType, note)
                showAddTxDialog = false
                Toast.makeText(context, "لین دین کامیابی سے درج کر لیا گیا", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun TransactionItemRow(
    tx: Transaction,
    onDelete: () -> Unit
) {
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    val dateString = sdf.format(Date(tx.date))
    val isUdhaar = tx.type == "UDHAAR"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isUdhaar) Color(0xFFFFF9F9) else Color(0xFFF9FFF9)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isUdhaar) Color(0xFFFFCDD2) else Color(0xFFC8E6C9)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isUdhaar) "کھاتہ ادھار دیا" else "رقم وصولی ملی",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isUdhaar) Color(0xFFC62828) else Color(0xFF2E7D32)
                )
                if (tx.note.isNotBlank()) {
                    Text(text = "تفصیل: ${tx.note}", fontSize = 12.sp, color = Color.DarkGray)
                }
                Text(text = dateString, fontSize = 10.sp, color = Color.Gray)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isUdhaar) "Rs. ${String.format("%,.0f", tx.amount)}" else "Rs. ${String.format("%,.0f", tx.amount)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (isUdhaar) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف کریں",
                        tint = Color.Gray.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ==================== INVENTORY / STOCK TAB ====================

@Composable
fun InventoryTab(
    viewModel: KhataViewModel,
    onAddProductClick: () -> Unit
) {
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val lowStock by viewModel.lowStockProducts.collectAsStateWithLifecycle()

    var activeSubTab by remember { mutableStateOf("ALL") } // "ALL" or "LOW_STOCK"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "اسٹاک مینجمنٹ (Inventory Management)",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary
            )

            Button(
                onClick = onAddProductClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("نئی آئٹم (+)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Stock filter tabs
        Row {
            FilterChip(
                selected = activeSubTab == "ALL",
                onClick = { activeSubTab = "ALL" },
                label = { Text("کل آئٹمز (${products.size})") }
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilterChip(
                selected = activeSubTab == "LOW_STOCK",
                onClick = { activeSubTab = "LOW_STOCK" },
                label = { Text("کم اسٹاک وارننگ (${lowStock.size})") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val currentList = if (activeSubTab == "LOW_STOCK") lowStock else products

        if (currentList.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.Gray.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("کوئی پروڈکٹ موجود نہیں ہے۔", color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(currentList) { product ->
                    ProductStockItemCard(product = product, onUpdateStock = { delta ->
                        viewModel.updateProductStock(product, product.stockQuantity + delta)
                    }, onDelete = {
                        viewModel.deleteProduct(product)
                    })
                }
            }
        }
    }
}

@Composable
fun ProductStockItemCard(
    product: Product,
    onUpdateStock: (Int) -> Unit,
    onDelete: () -> Unit
) {
    val isLow = product.stockQuantity <= 5

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isLow) Color(0xFFFF8A80) else Color.LightGray.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (product.barcode.isNotBlank()) {
                        Text(text = "بار کوڈ: ${product.barcode}", fontSize = 11.sp, color = Color.Gray)
                    }
                    if (product.supplierName.isNotBlank()) {
                        Text(text = "سپلائر: ${product.supplierName}", fontSize = 11.sp, color = Color.Gray)
                    }
                }

                if (isLow) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFFFEBEE), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("اسٹاک کم ہے", color = Color(0xFFD32F2F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Divider(color = Color.LightGray.copy(alpha = 0.4f))

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "خریداری قیمت: Rs. ${product.purchasePrice}", fontSize = 11.sp, color = Color.Gray)
                    Text(text = "فروش قیمت: Rs. ${product.salePrice}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    if (product.expiryDate != null) {
                        Text(text = "مدد ختم: ${product.expiryDate}", fontSize = 11.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                    }
                }

                // Inventory counter
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onUpdateStock(-1) }) {
                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "کم کریں")
                    }
                    Text(
                        text = "${product.stockQuantity} Qty",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(onClick = { onUpdateStock(1) }) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = "بڑھائیں", tint = MaterialTheme.colorScheme.primary)
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "آئٹم ہٹائیں", tint = Color.Gray.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

// ==================== BILLING / INVOICING TAB ====================

@Composable
fun BillingTab(viewModel: KhataViewModel) {
    val context = LocalContext.current
    val customers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val invoices by viewModel.allInvoices.collectAsStateWithLifecycle()

    var isCreatingBill by remember { mutableStateOf(false) }
    var selectedCustomerForBill by remember { mutableStateOf<Customer?>(null) }
    val selectedItems = remember { mutableStateListOf<Pair<Product, Int>>() } // Product and Quantity
    var invoiceNo by remember { mutableStateOf("INV-${(1000..9999).random()}") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (!isCreatingBill) {
            // Receipt history view / button to raise bill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ڈیجیٹل رسیدیں (Invoices Ledger)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(
                    onClick = {
                        isCreatingBill = true
                        selectedCustomerForBill = customers.firstOrNull()
                        selectedItems.clear()
                        invoiceNo = "INV-${(1000..9999).random()}"
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نیا بل بنائیں (+)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (invoices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("ابھی تک کوئی رسید نہیں بنائی گئی", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(invoices) { invoice ->
                        val matchedCust = customers.find { it.id == invoice.customerId }
                        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "رقم بل: ${invoice.invoiceNumber}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(text = sdf.format(Date(invoice.date)), fontSize = 11.sp, color = Color.Gray)
                                }
                                Text(text = "گاہک: ${matchedCust?.name ?: "Unknown"}", fontSize = 13.sp)
                                Text(text = "آئٹمز: ${invoice.itemsJson}", fontSize = 12.sp, color = Color.Gray)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "کل قیمت: Rs. ${String.format("%,.0f", invoice.totalAmount)}",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 15.sp
                                    )

                                    IconButton(
                                        onClick = {
                                            // Share invoice text format over social media
                                            val shareText = """
                                                --- MERA KHATA RECEIPT ---
                                                Invoice: ${invoice.invoiceNumber}
                                                Customer: ${matchedCust?.name ?: "User"}
                                                Items Details: ${invoice.itemsJson}
                                                ---------------------------
                                                Total Amount: Rs. ${invoice.totalAmount}
                                                Thank You for shopping with us!
                                                ---------------------------
                                                Powered by MeraKhata App
                                            """.trimIndent()
                                            val sendIntent: Intent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "لوکل بل شیئر کریں"))
                                        }
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Bill construction Tab
            Text(
                text = "نیا کسٹمر بل بنائیں ($invoiceNo)",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Step 1: Choose Customer
            Text(text = "گاہک منتخب کریں:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
            if (customers.isEmpty()) {
                Text(text = "کھاتا بنانے کے لئے پہلے کوئی گاہک درج کریں!", color = Color.Red, fontSize = 12.sp)
            } else {
                var expanded by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                        .clickable { expanded = true }
                        .padding(14.dp)
                ) {
                    Text(text = selectedCustomerForBill?.name ?: "گاہک منتخب کریں")
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        customers.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name) },
                                onClick = {
                                    selectedCustomerForBill = c
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Step 2: Choose Products
            Text(text = "پروڈکٹس اور مقدار شامل کریں (Add Products):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
            if (products.isEmpty()) {
                Text(text = "پہلے اسٹاک ٹیب میں جا کر آئٹمز شامل کریں!", color = Color.Gray, fontSize = 12.sp)
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(products) { p ->
                        val currentPairIdx = selectedItems.indexOfFirst { it.first.id == p.id }
                        val currentQty = if (currentPairIdx != -1) selectedItems[currentPairIdx].second else 0

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = p.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(text = "سائز قیمت: Rs. ${p.salePrice}", fontSize = 11.sp, color = Color.Gray)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (currentQty > 0) {
                                    IconButton(onClick = {
                                        val idx = selectedItems.indexOfFirst { it.first.id == p.id }
                                        if (selectedItems[idx].second == 1) {
                                            selectedItems.removeAt(idx)
                                        } else {
                                            selectedItems[idx] = selectedItems[idx].copy(second = selectedItems[idx].second - 1)
                                        }
                                    }) {
                                        Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Text(text = "$currentQty Qty", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                IconButton(onClick = {
                                    val idx = selectedItems.indexOfFirst { it.first.id == p.id }
                                    if (idx != -1) {
                                        selectedItems[idx] = selectedItems[idx].copy(second = selectedItems[idx].second + 1)
                                    } else {
                                        selectedItems.add(p to 1)
                                    }
                                }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp))

            // Subtotal Calculation
            val totalBillAmount = selectedItems.sumOf { it.first.salePrice * it.second }

            Text(
                text = "میزان رقم: Rs. ${String.format("%,.0f", totalBillAmount)}",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { isCreatingBill = false },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("کینسل")
                }

                Button(
                    onClick = {
                        if (selectedCustomerForBill == null) {
                            Toast.makeText(context, "گاہک منتخب کریں", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (selectedItems.isEmpty()) {
                            Toast.makeText(context, "کم از کم ایک پروڈکٹ شامل کریں", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        // Generate Invoice
                        val itemsList = selectedItems.map { InvoiceItemItem(it.first.name, it.second, it.first.salePrice) }
                        viewModel.generateInvoice(selectedCustomerForBill!!.id, invoiceNo, itemsList, totalBillAmount)

                        // Automatically ask if the user wants to add this as an Udhaar Diya on credit
                        viewModel.addTransaction(
                            selectedCustomerForBill!!.id,
                            totalBillAmount,
                            "UDHAAR",
                            "بل نمبر: $invoiceNo"
                        )

                        Toast.makeText(context, "بل کامیابی سے بن گیا اور کسٹمر کے کھاتے میں شامل کر دیا گیا۔", Toast.LENGTH_LONG).show()
                        isCreatingBill = false
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("بل محفوظ کریں", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==================== REPORTS & METRICS TAB ====================

@Composable
fun ReportsTab(viewModel: KhataViewModel) {
    val customers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val products by viewModel.allProducts.collectAsStateWithLifecycle()

    val totalUdhaarGiven = transactions.filter { it.type == "UDHAAR" }.sumOf { it.amount }
    val totalCollections = transactions.filter { it.type == "PAYMENT" }.sumOf { it.amount }
    val outstandingUdhaar = customers.filter { it.balance > 0 }.sumOf { it.balance }

    // Estimate Profit-Loss
    // (Buying vs Selling values of total stock in hand)
    val totalStockCost = products.sumOf { it.purchasePrice * it.stockQuantity }
    val totalStockValue = products.sumOf { it.salePrice * it.stockQuantity }
    val calculatedMargin = totalStockValue - totalStockCost

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "کاروباری تجزیہ و رپورٹس (Business Performance)",
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // General Stats Summary Grid
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "خلاصہ رپورٹ (Financial Summary)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("کل کسٹمر کھاتے (Total Customers):", fontSize = 13.sp, color = Color.Gray)
                    Text("${customers.size}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("باقی کسٹمر ادھار (Outstanding Credit):", fontSize = 13.sp, color = Color.Gray)
                    Text("Rs. ${String.format("%,.0f", outstandingUdhaar)}", fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F), fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("وصول کردہ رقم (Cash Collected today):", fontSize = 13.sp, color = Color.Gray)
                    Text("Rs. ${String.format("%,.0f", totalCollections)}", fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32), fontSize = 13.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Inventory Valuation & Estimated Margin Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
            border = BorderStroke(1.dp, Color(0xFFDCEDC8))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "منافع کی رپورٹ (Estimated Profit Margin)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF33691E))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("کل اسٹاک کی لاگت سائز (Total Stock Cost):", fontSize = 12.sp, color = Color.DarkGray)
                    Text("Rs. ${String.format("%,.0f", totalStockCost)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("کل اسٹاک کی متوقع قیمت فروش (Value):", fontSize = 12.sp, color = Color.DarkGray)
                    Text("Rs. ${String.format("%,.0f", totalStockValue)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Divider(color = Color(0xFFDCEDC8))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("متوقع منافع (Estimated Profit margin):", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF33691E))
                    Text("Rs. ${String.format("%,.0f", calculatedMargin)}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF2E7D32))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Debtors highlight list
        val biggestDebtors = customers.filter { it.balance > 0 }.sortedByDescending { it.balance }.take(5)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "بڑے نادہندگان (Biggest Debtors for Follow-ups)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFFC62828))
                Spacer(modifier = Modifier.height(12.dp))

                if (biggestDebtors.isEmpty()) {
                    Text("کوئی بقایا ادھار صارف نہیں ہے", fontSize = 12.sp, color = Color.Gray)
                } else {
                    biggestDebtors.forEach { debtor ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = debtor.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(text = "Rs. ${String.format("%,.0f", debtor.balance)}", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// ==================== ARTIFICIAL INTELLIGENCE HELPER TAB ====================

@Composable
fun AiSupportTab(viewModel: KhataViewModel) {
    val context = LocalContext.current
    val isParsing by viewModel.isSmartParsing.collectAsStateWithLifecycle()
    val parseResult by viewModel.smartParseResult.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()
    val customers by viewModel.allCustomers.collectAsStateWithLifecycle()

    var aiTabState by remember { mutableStateOf("VOICE_PARSE") } // "VOICE_PARSE" or "CHAT_SUPPORT"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Tab header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { aiTabState = "VOICE_PARSE" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (aiTabState == "VOICE_PARSE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    contentColor = if (aiTabState == "VOICE_PARSE") Color.White else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("اے آئی وائس انٹری", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { aiTabState = "CHAT_SUPPORT" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (aiTabState == "CHAT_SUPPORT") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    contentColor = if (aiTabState == "CHAT_SUPPORT") Color.White else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("اے آئی اکاؤنٹنٹ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (aiTabState == "VOICE_PARSE") {
            // Smart Entry NLP system
            var promptText by remember { mutableStateOf("") }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "اردو زبانی انٹری سسٹم (Smart Urdu NLP Parser)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "صرف ایک فقرے میں لکھیں یا بولیں جیسے: “علی کو 2500 کا سامان ادھار دیا“ یا “کامل نے 1000 روپے دیے“ اور ہمارا اے آئی اسے خود بخود کسٹمر، رقم اور قسم میں تقسیم کر دے گا۔",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text("یہاں لکھیں مثلاً: علی نے 3000 دیے", fontSize = 13.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        viewModel.parseVoiceOrTextPrompt(promptText)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    enabled = !isParsing
                ) {
                    if (isParsing) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اے آئی پروسیسنگ ہو رہی ہے...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تیزی سے انٹری بنائیں (AI Parse)", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Parse Result Confirmation display
                if (parseResult != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                        border = BorderStroke(1.dp, Color(0xFFC8E6C9))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "تجزیہ کردہ تفصیلات (Parsed Details)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFDCEDC8), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    val pct = (parseResult!!.confidence * 100).toInt()
                                    Text("درستگی: $pct%", color = Color(0xFF33691E), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(text = "گاہک کا نام: ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(text = parseResult!!.customerName.ifBlank { "(درج نہیں)" }, fontSize = 13.sp)
                            }
                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(text = "رقم (Rupya): ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(text = "Rs. ${parseResult!!.amount}", fontSize = 13.sp)
                            }
                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(text = "انٹری کی قسم: ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                val urduType = if (parseResult!!.type == "UDHAAR") "ادھار دیا (Udhaar)" else "وصولی ملی (Got)"
                                Text(text = urduType, fontSize = 13.sp, color = if (parseResult!!.type == "UDHAAR") Color(0xFFC62828) else Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(text = "آئٹم/تفصیل: ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(text = parseResult!!.note.ifBlank { "کوئی نوٹ نہیں" }, fontSize = 13.sp)
                            }

                            if (parseResult!!.explanation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = "وضاحت: ${parseResult!!.explanation}", fontSize = 12.sp, color = Color.DarkGray)
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Action button to write direct to DB
                            Button(
                                onClick = {
                                    // Try to match or create a customer
                                    var matchedCustomer = customers.find {
                                        it.name.contains(parseResult!!.customerName, ignoreCase = true) ||
                                                parseResult!!.customerName.contains(it.name, ignoreCase = true)
                                    }

                                    if (matchedCustomer == null && parseResult!!.customerName.isNotBlank()) {
                                        // Auto-create customer
                                        viewModel.addCustomer(parseResult!!.customerName, "0300-XXXXXXX", "AI Added", 20000.0)
                                        Toast.makeText(context, "نیا کسٹمر ${parseResult!!.customerName} شامل کر دیا گیا۔", Toast.LENGTH_SHORT).show()
                                        
                                        // Give DB a micro-moment to insert and find customer
                                        matchedCustomer = Customer(id = (customers.maxByOrNull { it.id }?.id ?: 0) + 1, name = parseResult!!.customerName, phone = "")
                                    }

                                    val targetId = matchedCustomer?.id ?: (customers.firstOrNull()?.id ?: 1)
                                    viewModel.addTransaction(
                                        customerId = targetId,
                                        amount = parseResult!!.amount,
                                        type = parseResult!!.type,
                                        note = parseResult!!.note.ifBlank { "AI entry" }
                                    )

                                    Toast.makeText(context, "کھاتہ کامیابی سے براہ راست محفوظ کر لیا گیا!", Toast.LENGTH_LONG).show()
                                    viewModel.clearSmartParse()
                                    promptText = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF33691E))
                            ) {
                                Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("کھاتہ میں ابھی درج کریں", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Financial AI Chatbot Companion
            var chatInputText by remember { mutableStateOf("") }
            val lazyListState = rememberLazyListState()

            LaunchedEffect(chatMessages.size) {
                if (chatMessages.isNotEmpty()) {
                    lazyListState.animateScrollToItem(chatMessages.size - 1)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chatMessages) { msg ->
                        val isUser = msg.sender == "USER"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isUser) 16.dp else 0.dp,
                                            bottomEnd = if (isUser) 0.dp else 16.dp
                                        )
                                    )
                                    .background(
                                        if (isUser) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.35f)
                                    )
                                    .padding(14.dp)
                                    .widthIn(max = 280.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    color = if (isUser) Color.White else Color.Black,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    if (isChatLoading) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.LightGray.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("معاون حساب کر رہا ہے...", fontSize = 11.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Chat Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chatInputText,
                        onValueChange = { chatInputText = it },
                        placeholder = { Text("اے آئی سے کاروبار کا سوال پوچھیں...", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (chatInputText.isNotBlank()) {
                                viewModel.sendChatMessage(chatInputText)
                                chatInputText = ""
                            }
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

// ==================== MODAL DIALOGS IMPLEMENTATIONS ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String, address: String, creditLimit: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var creditLimit by remember { mutableStateOf("50000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "نیا کسٹمر کھاتہ بنائیں", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("گاہک کا نام (Customer Name)*") },
                    modifier = Modifier.testTag("customer_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("موبائل نمبر (e.g., 03001234567)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.testTag("customer_phone_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("کاروباری پتہ / رہائش") }
                )
                OutlinedTextField(
                    value = creditLimit,
                    onValueChange = { creditLimit = it },
                    label = { Text("کریڈٹ حد (PKR Credit Limit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || phone.isBlank()) return@Button
                    val limitVal = creditLimit.toDoubleOrNull() ?: 50000.0
                    onConfirm(name, phone, address, limitVal)
                },
                modifier = Modifier.testTag("customer_confirm_save_btn")
            ) {
                Text("محفوظ کریں", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("منسوخ")
            }
        }
    )
}

@Composable
fun AddTransactionDialog(
    type: String,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, note: String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val title = if (type == "UDHAAR") "کتنا ادھار دیا؟" else "کتنی رقم وصول کی؟"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("رقم روپے میں (PKR Amount)*") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("تفصیل (مثلاً: آٹا، چینی، گھی)") },
                    placeholder = { Text("کیا خریدا / ادائیگی کی تفصیل") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amtVal = amount.toDoubleOrNull() ?: 0.0
                    if (amtVal <= 0) return@Button
                    onConfirm(amtVal, note)
                }
            ) {
                Text("درج کریں", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("منسوخ")
            }
        }
    )
}

@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, barcode: String, purchase: Double, sale: Double, stock: Int, expiry: String?, supplier: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var purchasePrice by remember { mutableStateOf("") }
    var salePrice by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("") }
    var supplierLine by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "نیا آئٹم اسٹاک میں شامل کریں", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("پروڈکٹ کا نام (Product Name)*") })
                OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("بار کوڈ / نمبر (SKU)") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchasePrice,
                        onValueChange = { purchasePrice = it },
                        label = { Text("خریداری قیمت") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = salePrice,
                        onValueChange = { salePrice = it },
                        label = { Text("فلو قیمت (Sale)*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it },
                    label = { Text("ابتدائی اسٹاک مقدار (Quantity)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(value = supplierLine, onValueChange = { supplierLine = it }, label = { Text("سپلائر کا نام (Supplier)") })
                OutlinedTextField(value = expiryDate, onValueChange = { expiryDate = it }, label = { Text("مدت ختم تاریخ (e.g. 2026-12-31)") })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || salePrice.toDoubleOrNull() == null) return@Button
                    onConfirm(
                        name,
                        barcode,
                        purchasePrice.toDoubleOrNull() ?: 0.0,
                        salePrice.toDoubleOrNull() ?: 0.0,
                        qty.toIntOrNull() ?: 0,
                        expiryDate.ifBlank { null },
                        supplierLine
                    )
                }
            ) {
                Text("سٹاک میں ڈالیں", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("کینسل")
            }
        }
    )
}
