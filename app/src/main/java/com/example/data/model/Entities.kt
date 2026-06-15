package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "businesses")
data class Business(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String,
    val phone: String
)

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val businessId: Int = 1,
    val name: String,
    val phone: String,
    val address: String = "",
    val creditLimit: Double = 50000.0,
    val balance: Double = 0.0 // positive balance = they owe us (Udhaar given), negative = we owe them (advance)
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int,
    val amount: Double,
    val type: String, // "UDHAAR" (Credit given) or "PAYMENT" (Received)
    val note: String,
    val date: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val barcode: String = "",
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val stockQuantity: Int = 0,
    val expiryDate: String? = null,
    val supplierName: String = ""
)

@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int,
    val itemsJson: String, // JSON representation of simple transaction list items [[name, qty, price]]
    val totalAmount: Double,
    val date: Long = System.currentTimeMillis(),
    val invoiceNumber: String
)
