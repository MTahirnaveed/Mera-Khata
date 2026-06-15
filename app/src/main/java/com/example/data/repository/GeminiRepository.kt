package com.example.data.repository

import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GeminiApiClient
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GenerationConfig
import com.example.data.api.Part
import com.example.data.api.SmartEntryResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GeminiRepository {
    private val apiService = GeminiApiClient.service
    private val moshi = GeminiApiClient.moshiParser
    private val resultAdapter = moshi.adapter(SmartEntryResult::class.java)

    suspend fun parseSmartEntry(speechOrText: String): SmartEntryResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // Friendly mock fallback for testing without keys
            return@withContext SmartEntryResult(
                amount = 2500.0,
                customerName = "Ali",
                type = "UDHAAR",
                note = "Aata, Chini",
                confidence = 0.95,
                explanation = "Ali ko 2500 ka saman udhaar diya (Simulated - set Gemini key in Secrets to use direct AI parsing)"
            )
        }

        val prompt = """
            You are a helpful business ledger parser for South Asian shopkeepers using MeraKhata app.
            Analyze this input text and extract credit/debit transaction details. The text can be in Urdu, Roman Urdu, or English.
            Extract the following parameters:
            - amount: The numerical amount in Rupees (PKR). Default to 0.0 if not found.
            - customerName: Person name. If none, leave blank.
            - type: "UDHAAR" if credit given (shopkeeper gave items on credit or lent money), "PAYMENT" if cash/payment received, or "EXPENSE" if shop utility/expense.
            - note: What items they bought or what expense it was (e.g., "Aata", "Chini", "Bijli Bill"). Summarize in 2-3 words.
            - confidence: A value from 0.0 to 1.0 indicating your confidence.
            - explanation: A short 1-sentence explanation of what was parsed in elegant Urdu script (e.g., "Ali ko 2500 rupay ka udhaar dia gya").

            Input: "$speechOrText"
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json"
            )
        )

        try {
            val response = apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                resultAdapter.fromJson(jsonText) ?: SmartEntryResult()
            } else {
                SmartEntryResult(explanation = "Adhoori maloomat mili hain.")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            SmartEntryResult(explanation = "Raftar sust hai ya API Key check karein: ${e.localizedMessage}")
        }
    }

    suspend fun askFinancialAssistant(chatHistory: List<Content>, contextData: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "السلام علیکم! میرا کھاتا کا اے آئی معاون حاضر ہے۔ براہِ کرم گوگل اے آئی اسٹوڈیو کے 'Secrets Panel' میں اپنی GEMINI_API_KEY فعال کریں۔ تب یہ آپ کے کاروبار کا لائیو اور زبردست جائزہ لے کر حسابات بتا سکے گا۔ اب کے لیے آپ فرضی ڈیٹا پر سوالات آزما سکتے ہیں۔\n\nمثال کے طور پر، آپ پوچھ سکتے ہیں:\n- کس کا سب سے زیادہ ادھار ہے؟\n- اس مہینے کتنا منافع ہوا؟"
        }

        val systemInstructionText = """
            You are MeraKhata's AI Financial Assistant, helping small businesses in Pakistan / South Asia.
            You must reply in polite, elegant Urdu (using Nastaliq/Urdu script by default or Roman Urdu if the user typed in Roman Urdu).
            Keep your answers concise, practical, and highly helpful, formatted with bold highlights and bullet points if listing things.
            Always use Pakistani context, currency symbols (Rs. or Sikka / Rupya).
            
            Here is the current real-time state of the registry, inventory, and accounts in the database:
            $contextData
            
            Use this database state to answer queries accurately! If asked who owes the most, find the customer from the balance sheet (where balance > 0 is Udhaar, and larger is more owed). Let them know exact customer names, phone numbers, and figures from this list.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = chatHistory,
            systemInstruction = Content(parts = listOf(Part(text = systemInstructionText)))
        )

        try {
            val response = apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "معذرت، ابھی جواب نہیں مل سکا۔ دوبارہ کوشش کریں!"
        } catch (e: Exception) {
            "انٹرنیٹ کنکشن چیک کریں یا دوبارہ کوشش کریں۔ غلطی: ${e.localizedMessage}"
        }
    }
}
