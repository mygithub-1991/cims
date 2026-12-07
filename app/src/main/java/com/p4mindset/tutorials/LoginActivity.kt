
package com.p4mindset.tutorials

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.p4mindset.tutorials.auth.SessionManager
import com.p4mindset.tutorials.presentation.login.LoginUiState
import com.p4mindset.tutorials.presentation.login.LoginViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginActivity : AppCompatActivity() {

    private val viewModel: LoginViewModel by viewModels()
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

        setupObservers()

        btnLogin.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()
            viewModel.login(username, password)
        }
    }

    private fun setupObservers() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is LoginUiState.Idle -> {
                    showLoading(false)
                }
                is LoginUiState.Loading -> {
                    showLoading(true)
                }
                is LoginUiState.Success -> {
                    showLoading(false)
                    ToastHelper.success(this, "Welcome ${state.userName}!")
                    navigateToDashboard()
                }
                is LoginUiState.Error -> {
                    showLoading(false)
                    ToastHelper.error(this, state.message)
                }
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
        val parent = com.p4mindset.tutorials.auth.Access.isParent(this)
        startActivity(Intent(this, if (parent) ParentPortalActivity::class.java else DashboardActivity::class.java))
        finish()
    }
}
