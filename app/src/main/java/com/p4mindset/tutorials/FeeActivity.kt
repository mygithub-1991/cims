package com.p4mindset.tutorials

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.launch
import java.util.*

class FeeActivity : AppCompatActivity() {

    private lateinit var spinner: Spinner
    private lateinit var tvTotal: TextView
    private lateinit var tvPaid: TextView
    private lateinit var tvPending: TextView
    private lateinit var cardInfo: MaterialCardView
    private lateinit var etAmount: EditText
    private var selectedStudent: Student? = null
    private lateinit var studentsList: List<Student>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fee)

        spinner = findViewById(R.id.spinnerFeeStudents)
        tvTotal = findViewById(R.id.tvTotalFees)
        tvPaid = findViewById(R.id.tvPaidFees)
        tvPending = findViewById(R.id.tvPendingFees)
        cardInfo = findViewById(R.id.cardFeeInfo)
        etAmount = findViewById(R.id.etPayAmount)
        val btnPay = findViewById<Button>(R.id.btnPayFee)

        // Load students into spinner
        lifecycleScope.launch {
            studentsList = AppDatabase.getDatabase(this@FeeActivity).appDao().getAllStudents()
            val studentNames = studentsList.map { "${it.name} (Roll: ${it.rollNumber})" }
            val adapter = ArrayAdapter(this@FeeActivity, android.R.layout.simple_spinner_item, studentNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
        }

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedStudent = studentsList[position]
                updateFeeDisplay()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedStudent = null
                cardInfo.visibility = View.GONE
            }
        }

        btnPay.setOnClickListener {
            processPayment()
        }
    }

    private fun updateFeeDisplay() {
        selectedStudent?.let {
            tvTotal.text = "Total Fees: ₹${it.totalFees}"
            tvPaid.text = "Paid Fees: ₹${it.paidFees}"
            tvPending.text = "Pending Fees: ₹${it.totalFees - it.paidFees}"
            cardInfo.visibility = View.VISIBLE
        }
    }

    private fun processPayment() {
        val amountStr = etAmount.text.toString()
        val student = selectedStudent

        if (amountStr.isNotEmpty() && student != null) {
            val payAmount = amountStr.toDouble()
            val newPaidAmount = student.paidFees + payAmount

            if (newPaidAmount > student.totalFees) {
                Toast.makeText(this, "Amount exceeds total fees", Toast.LENGTH_SHORT).show()
                return
            }

            lifecycleScope.launch {
                val db = AppDatabase.getDatabase(this@FeeActivity)
                
                // 1. Record the transaction
                val feeRecord = FeeRecord(
                    studentId = student.id,
                    amountPaid = payAmount,
                    date = Calendar.getInstance().timeInMillis,
                    remarks = "Fee Payment"
                )
                db.appDao().insertFeeRecord(feeRecord)

                // 2. Update student record
                val updatedStudent = student.copy(paidFees = newPaidAmount)
                db.appDao().updateStudent(updatedStudent)

                // 3. Update local reference and UI
                selectedStudent = updatedStudent
                updateFeeDisplay()
                etAmount.text.clear()
                
                Toast.makeText(this@FeeActivity, "Payment Recorded Successfully", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "Please select student and enter amount", Toast.LENGTH_SHORT).show()
        }
    }
}
