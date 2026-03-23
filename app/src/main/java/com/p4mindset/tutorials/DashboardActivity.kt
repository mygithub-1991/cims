package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView

class DashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        // Setup Toolbar Logout
        findViewById<ImageButton>(R.id.btnLogout).setOnClickListener {
            logout()
        }

        // Module Navigation
        findViewById<MaterialCardView>(R.id.cardStudents).setOnClickListener {
            startActivity(Intent(this, StudentListActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardTeachers).setOnClickListener {
            startActivity(Intent(this, TeacherListActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardBatches).setOnClickListener {
            startActivity(Intent(this, BatchListActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardAttendance).setOnClickListener {
            startActivity(Intent(this, AttendanceActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardFees).setOnClickListener {
            startActivity(Intent(this, FeeActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardReports).setOnClickListener {
            startActivity(Intent(this, ReportsActivity::class.java))
        }
    }

    private fun logout() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
    }
}
