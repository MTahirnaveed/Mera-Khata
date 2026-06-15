package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.Content
import com.example.data.api.Part
import com.example.data.api.SmartEntryResult
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.Transaction
import com.example.data.model.Product
import com.example.data.model.Invoice
import com.example.data.repository.GeminiRepository
import com.example.data.repository.KhataRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ChatMessage(
    val sender: String, // "USER" or "AI"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class InvoiceItemItem(
    val name: String,
    val qty: Int,
    val price: Double
)

class KhataViewModel(
    private val repository: KhataRepository,
    private val geminiRepository: GeminiRepository
) : ViewModel() {

    // Active Navigation / Tab state
    private val _activeTab = MutableStateFlow("LEDGER")
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    // Customer Detail state
    private val _selectedCustomer = MutableStateFlow<Customer?>(null)
    val selectedCustomer: StateFlow<Customer?> = _selectedCustomer.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Screen Collections
    val allCustomers: StateFlow<List<Customer>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allCustomers
            } else {
                repository.searchCustomers(query)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedCustomerTransactions: StateFlow<List<Transaction>> = _selectedCustomer
        .flatMapLatest { customer ->
            if (customer != null) {
                repository.getTransactionsForCustomer(customer.id)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<Product>> = repository.lowStockProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInvoices: StateFlow<List<Invoice>> = repository.allInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // NLP parser state
    private val _isSmartParsing = MutableStateFlow(false)
    val isSmartParsing: StateFlow<Boolean> = _isSmartParsing.asStateFlow()

    private val _smartParseResult = MutableStateFlow<SmartEntryResult?>(null)
    val smartParseResult: StateFlow<SmartEntryResult?> = _smartParseResult.asStateFlow()

    // Chat assistant state
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage("AI", "السلام علیکم! میں آپ کا 'میرا کھاتا' ٹیمپلیٹ اسسٹنٹ ہوں۔ آپ مجھ سے اپنے کاروبار کی تفصیلات پوچھ سکتے ہیں جیسے کہ:\n\n- 'پرافٹ کتنا ہوا ہے؟'\n- 'سب سے زیادہ ادھار کس پر ہے؟'\n- 'کم اسٹاک والے کون سے پروڈکٹس ہیں؟'")
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    fun setActiveTab(tab: String) {
        _activeTab.value = tab
    }

    fun selectCustomer(customer: Customer?) {
        _selectedCustomer.value = customer
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Core Ledger Operations ---
    fun addCustomer(name: String, phone: String, address: String = "", creditLimit: Double = 50000.0) {
        viewModelScope.launch {
            val newCustomer = Customer(
                name = name,
                phone = phone,
                address = address,
                creditLimit = creditLimit,
                balance = 0.0
            )
            repository.insertCustomer(newCustomer)
        }
    }

    fun addTransaction(customerId: Int, amount: Double, type: String, note: String) {
        viewModelScope.launch {
            val transaction = Transaction(
                customerId = customerId,
                amount = amount,
                type = type,
                note = note
            )
            repository.insertTransaction(transaction)
            
            // Re-select dynamic customer to refresh balance view
            val updated = allCustomers.value.find { it.id == customerId }
            if (_selectedCustomer.value?.id == customerId) {
                _selectedCustomer.value = updated
            }
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            val updated = allCustomers.value.find { it.id == transaction.customerId }
            if (_selectedCustomer.value?.id == transaction.customerId) {
                _selectedCustomer.value = updated
            }
        }
    }

    fun deleteCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            if (_selectedCustomer.value?.id == customer.id) {
                _selectedCustomer.value = null
            }
        }
    }

    // --- Inventory Operations ---
    fun addProduct(
        name: String,
        barcode: String = "",
        purchasePrice: Double = 0.0,
        salePrice: Double = 0.0,
        stock: Int = 0,
        expiry: String? = null,
        supplier: String = ""
    ) {
        viewModelScope.launch {
            val product = Product(
                name = name,
                barcode = barcode,
                purchasePrice = purchasePrice,
                salePrice = salePrice,
                stockQuantity = stock,
                expiryDate = expiry,
                supplierName = supplier
            )
            repository.insertProduct(product)
        }
    }

    fun updateProductStock(product: Product, newStock: Int) {
        viewModelScope.launch {
            val updated = product.copy(stockQuantity = newStock)
            repository.updateProduct(updated)
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    // --- Invoice Operations ---
    fun generateInvoice(customerId: Int, invoiceNumber: String, items: List<InvoiceItemItem>, total: Double) {
        viewModelScope.launch {
            // Encode simple list to string
            val itemsString = items.joinToString("; ") { "${it.name} (${it.qty}x ${it.price} Rs)" }
            val invoice = Invoice(
                customerId = customerId,
                itemsJson = itemsString,
                totalAmount = total,
                invoiceNumber = invoiceNumber
            )
            repository.insertInvoice(invoice)
        }
    }

    // --- AI Smart Entry System ---
    fun parseVoiceOrTextPrompt(input: String) {
        if (input.isBlank()) return
        _isSmartParsing.value = true
        _smartParseResult.value = null
        viewModelScope.launch {
            val result = geminiRepository.parseSmartEntry(input)
            _smartParseResult.value = result
            _isSmartParsing.value = false
        }
    }

    fun clearSmartParse() {
        _smartParseResult.value = null
    }

    // --- AI Chat Assistant ---
    fun sendChatMessage(userText: String) {
        if (userText.isBlank()) return

        val userMsg = ChatMessage("USER", userText)
        _chatMessages.update { it + userMsg }
        _isChatLoading.value = true

        viewModelScope.launch {
            // Build dynamic Context data of current ledger, sales, expenses, and low-stock products to inject as prompt background
            val contextData = buildContextString()
            
            // Map our ChatMessage model to Gemini SDK Content format
            val history = _chatMessages.value.map { msg ->
                val role = if (msg.sender == "USER") "user" else "model"
                Content(parts = listOf(Part(text = msg.text)), role = role)
            }

            val aiReply = geminiRepository.askFinancialAssistant(history, contextData)
            val responseMsg = ChatMessage("AI", aiReply)
            _chatMessages.update { it + responseMsg }
            _isChatLoading.value = false
        }
    }

    private fun buildContextString(): String {
        val sb = StringBuilder()
        
        // Customers list & balances
        sb.append("CUSTOMERS:\n")
        val customers = allCustomers.value
        if (customers.isEmpty()) {
            sb.append("- No customers registered yet.\n")
        } else {
            customers.forEach {
                sb.append("- ${it.name} (Phone: ${it.phone}, current balance: Rs. ${it.balance} - positive means they owe us Udhaar)\n")
            }
        }

        // Transactions breakdown
        val txs = allTransactions.value
        val totalUdhaar = txs.filter { it.type == "UDHAAR" }.sumOf { it.amount }
        val totalPayment = txs.filter { it.type == "PAYMENT" }.sumOf { it.amount }
        sb.append("\nTRANSACTION METRICS:\n")
        sb.append("- Total Udhaar Given: Rs. $totalUdhaar\n")
        sb.append("- Total Payments Received: Rs. $totalPayment\n")
        sb.append("- Net Ledger Balance (Receivables): Rs. ${totalUdhaar - totalPayment}\n")
        sb.append("- Total Transactions Entered: ${txs.size}\n")

        // Inventory Stock
        val products = allProducts.value
        sb.append("\nINVENTORY:\n")
        if (products.isEmpty()) {
            sb.append("- No products added to local inventory list.\n")
        } else {
            products.forEach {
                sb.append("- ${it.name} (Price: Rs. ${it.salePrice}, Buying: Rs. ${it.purchasePrice}, Stock: ${it.stockQuantity}, Expiry: ${it.expiryDate ?: "None"})\n")
            }
        }
        
        return sb.toString()
    }
}
