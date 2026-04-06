
package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.p4mindset.tutorials.api.LoginRequest
import com.p4mindset.tutorials.api.RetrofitClient
import com.p4mindset.tutorials.auth.SessionManager
import com.p4mindset.tutorials.utils.NetworkUtils
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Switch to app theme after splash screen
        setTheme(R.style.Theme_P4MindsetTutorial)

        // Initialize session manager
        sessionManager = SessionManager(this)

        // Check if already logged in
        if (sessionManager.isLoggedIn()) {
            navigateToDashboard()
            return
        }

        setContentView(R.layout.activity_login)

        etUsername = findViewById(R.id.username)
        etPassword = findViewById(R.id.password)
        btnLogin = findViewById(R.id.loginBtn)
        progressBar = findViewById(R.id.progressBar)

        btnLogin.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                ToastHelper.error(this, "Please enter username and password")
                return@setOnClickListener
            }

            performLogin(username, password)
        }
    }

    private fun performLogin(username: String, password: String) {
        // Check network connectivity
        if (!NetworkUtils.isNetworkAvailable(this)) {
            ToastHelper.error(this, "No internet connection. Login requires network access.")
            return
        }

        // Show loading
        showLoading(true)

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.login(
                    LoginRequest(username, password)
                )

                showLoading(false)

                if (response.isSuccessful && response.body() != null) {
                    val loginResponse = response.body()!!

                    // Save session data
                    sessionManager.saveAuthToken(loginResponse.accessToken)
                    sessionManager.saveUserData(loginResponse.user)

                    // Set token in Retrofit client
                    RetrofitClient.setAuthToken(loginResponse.accessToken)

                    // Show success message
                    ToastHelper.success(
                        this@LoginActivity,
                        "Welcome ${loginResponse.user.fullName}!"
                    )

                    // Navigate to dashboard
                    navigateToDashboard()
                } else {
                    val errorMessage = when (response.code()) {
                        401 -> "Invalid username or password"
                        403 -> "Account is inactive"
                        else -> "Login failed. Please try again."
                    }
                    ToastHelper.error(this@LoginActivity, errorMessage)
                }
            } catch (e: Exception) {
                showLoading(false)
                ToastHelper.error(
                    this@LoginActivity,
                    "Login failed: ${e.message ?: "Unknown error"}"
                )
                e.printStackTrace()
            }
        }
    }

    private fun showLoading(show: Boolean) {
        if (show) {
            progressBar.visibility = View.VISIBLE
            btnLogin.isEnabled = false
            btnLogin.text = "Logging in..."
        } else {
            progressBar.visibility = View.GONE
            btnLogin.isEnabled = true
            btnLogin.text = "Login"
        }
    }

    private fun navigateToDashboard() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }
}
