package com.example.data.repository

import com.example.data.local.KhataDao
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.Transaction
import com.example.data.model.Product
import com.example.data.model.Invoice
import kotlinx.coroutines.flow.Flow

class KhataRepository(private val khataDao: KhataDao) {

    val allBusinesses: Flow<List<Business>> = khataDao.getAllBusinesses()
    val allCustomers: Flow<List<Customer>> = khataDao.getAllCustomers()
    val allTransactions: Flow<List<Transaction>> = khataDao.getAllTransactions()
    val allProducts: Flow<List<Product>> = khataDao.getAllProducts()
    val lowStockProducts: Flow<List<Product>> = khataDao.getLowStockProducts()
    val allInvoices: Flow<List<Invoice>> = khataDao.getAllInvoices()

    suspend fun insertBusiness(business: Business) = khataDao.insertBusiness(business)

    fun getCustomerById(id: Int): Flow<Customer?> = khataDao.getCustomerById(id)

    fun searchCustomers(query: String): Flow<List<Customer>> = khataDao.searchCustomers(query)

    suspend fun insertCustomer(customer: Customer) = khataDao.insertCustomer(customer)

    suspend fun updateCustomer(customer: Customer) = khataDao.updateCustomer(customer)

    suspend fun deleteCustomer(customer: Customer) = khataDao.deleteCustomer(customer)

    fun getTransactionsForCustomer(customerId: Int): Flow<List<Transaction>> = 
        khataDao.getTransactionsForCustomer(customerId)

    suspend fun insertTransaction(transaction: Transaction): Long {
        // Automatically adjust the customer's balance based on transaction type
        val customer = khataDao.getCustomerByIdSync(transaction.customerId)
        if (customer != null) {
            val balanceDelta = if (transaction.type == "UDHAAR") {
                transaction.amount // credit given: they owe us more
            } else {
                -transaction.amount // payment received: they owe us less
            }
            val updatedCustomer = customer.copy(balance = customer.balance + balanceDelta)
            khataDao.updateCustomer(updatedCustomer)
        }
        return khataDao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        val customer = khataDao.getCustomerByIdSync(transaction.customerId)
        if (customer != null) {
            val balanceDelta = if (transaction.type == "UDHAAR") {
                -transaction.amount // reversing credit given: subtract from balance
            } else {
                transaction.amount // reversing payment received: add back to balance
            }
            val updatedCustomer = customer.copy(balance = customer.balance + balanceDelta)
            khataDao.updateCustomer(updatedCustomer)
        }
        khataDao.deleteTransaction(transaction)
    }

    suspend fun insertProduct(product: Product) = khataDao.insertProduct(product)

    suspend fun updateProduct(product: Product) = khataDao.updateProduct(product)

    suspend fun deleteProduct(product: Product) = khataDao.deleteProduct(product)

    suspend fun insertInvoice(invoice: Invoice) = khataDao.insertInvoice(invoice)
}
