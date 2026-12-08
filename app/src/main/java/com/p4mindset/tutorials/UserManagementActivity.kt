package com.p4mindset.tutorials

import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.p4mindset.tutorials.api.AppUser
import com.p4mindset.tutorials.api.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// shortcut: online-only (users live on the server). Parent-child linking matches local students by name; upgrade if names repeat.
/** Admin: add staff and parent logins, change roles, reset passwords, link parents to children. */
class UserManagementActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "users"

    private val roles = listOf("admin", "accountant", "reception", "teacher", "parent")
    private lateinit var content: LinearLayout
    private lateinit var searchView: SearchView
    private var all: List<AppUser> = emptyList()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_page)
        setupNavigationDrawer(R.id.toolbar, "Users")
        content = findViewById(R.id.content)
        val top = findViewById<LinearLayout>(R.id.top)
        top.setPadding(0, 0, 0, 0)
        searchView = SearchView(this).apply {
            setIconifiedByDefault(false); queryHint = "Search by name, username or email..."
            setBackgroundColor(ContextCompat.getColor(context, R.color.card_background)); elevation = dp(2).toFloat()
            setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(q: String?) = false.also { render() }
                override fun onQueryTextChange(q: String?) = false.also { render() }
            })
        }
        top.addView(searchView)
        top.addView(TextView(this).apply {
            text = "Announce to parents"; textSize = 14f; setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.primaryColor)); setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { announce() }
        })
        findViewById<FloatingActionButton>(R.id.fab).apply {
            visibility = android.view.View.VISIBLE
            backgroundTintList = android.content.res.ColorStateList.valueOf(ContextCompat.getColor(context, R.color.secondaryColor))
            imageTintList = android.content.res.ColorStateList.valueOf(0xFFFFFFFF.toInt())
            setOnClickListener { form(null) }
        }
    }

    override fun onResume() { super.onResume(); load() }

    private fun load() {
        lifecycleScope.launch {
            try {
                val r = RetrofitClient.apiService.getUsers()
                if (!r.isSuccessful) { all = emptyList(); render("Could not load (${r.code()})"); return@launch }
                all = r.body().orEmpty(); render()
            } catch (e: Exception) { all = emptyList(); render("No connection - users need internet") }
        }
    }

    private fun render(error: String? = null) {
        content.removeAllViews()
        val gray = ContextCompat.getColor(this, R.color.textColorLight)
        val q = searchView.query.toString().trim().lowercase()
        val list = all.filter { q.isEmpty() || it.fullName.lowercase().contains(q) || it.username.lowercase().contains(q) || it.email.lowercase().contains(q) }
        content.addView(TextView(this).apply { text = "${list.size} users  ·  ${list.count { it.isActive }} active"; textSize = 13f; setTextColor(gray); setPadding(dp(4), dp(8), dp(4), dp(12)) })
        if (list.isEmpty()) content.addView(TextView(this).apply { text = error ?: "No users"; setTextColor(gray); setPadding(dp(8), dp(24), dp(8), 0) })
        list.forEach { u ->
            content.addView(MaterialCardView(this).apply {
                radius = resources.getDimension(R.dimen.card_corner_radius); cardElevation = resources.getDimension(R.dimen.card_elevation)
                setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_background))
                isClickable = true; isFocusable = true
                setOnClickListener { actions(u) }
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12))
                    addView(TextView(context).apply { text = u.fullName; textSize = 17f; setTextColor(ContextCompat.getColor(context, R.color.secondaryTextColor)); setTypeface(typeface, android.graphics.Typeface.BOLD) })
                    addView(TextView(context).apply { text = "${u.username}  ·  ${u.email}"; textSize = 13f; setTextColor(gray) })
                    addView(TextView(context).apply {
                        text = u.role.uppercase() + if (u.isActive) "" else "  ·  INACTIVE"
                        textSize = 13f; setTextColor(if (u.isActive) gray else 0xFFC62828.toInt())
                    })
                })
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
    }

    private fun actions(u: AppUser) {
        val items = mutableListOf<Pair<String, () -> Unit>>("Edit" to { form(u) }, "Reset password" to { resetPassword(u) })
        if (u.role == "parent") items.add(0, "Link children" to { linkChildren(u) })
        items += "Delete" to {
            AlertDialog.Builder(this).setMessage("Delete user \"${u.username}\"? They can no longer sign in.").setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ -> call { RetrofitClient.apiService.deleteUser(u.id) } }.show()
        }
        AlertDialog.Builder(this).setTitle(u.fullName).setItems(items.map { it.first }.toTypedArray()) { _, i -> items[i].second() }.show()
    }

    private fun call(block: suspend () -> retrofit2.Response<*>) {
        lifecycleScope.launch {
            try {
                val r = block()
                if (!r.isSuccessful) toast("Failed: " + (r.errorBody()?.string()?.let { Regex("\"detail\":\"([^\"]*)\"").find(it)?.groupValues?.get(1) ?: it } ?: r.code().toString()))
            } catch (e: Exception) { toast("No connection") }
            load()
        }
    }

    private fun form(u: AppUser?) {
        fun et(h: String, v: String?, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply { hint = h; setText(v ?: ""); inputType = type; maxLines = 1 }
        val name = et("Full name *", u?.fullName)
        val username = et("Username *", u?.username).apply { isEnabled = u == null }
        val email = et("Email *", u?.email, InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val password = et("Password * (min 6 characters)", null, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        val role = Spinner(this).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, roles)
            setSelection(roles.indexOf(u?.role ?: "reception").coerceAtLeast(0))
        }
        val active = android.widget.CheckBox(this).apply { text = "Active (can sign in)"; isChecked = u?.isActive ?: true }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0)
            listOf(name, username, email).forEach { addView(it) }
            if (u == null) addView(password) else addView(active)
            addView(role)
        }
        val dlg = AlertDialog.Builder(this).setTitle(if (u == null) "New user" else "Edit user").setView(android.widget.ScrollView(this).apply { addView(box) })
            .setNegativeButton("Cancel", null).setPositiveButton("Save", null).create()
        dlg.setOnShowListener {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (name.text.isBlank() || email.text.isBlank() || (u == null && (username.text.isBlank() || password.text.length < 6))) {
                    toast("Fill name, email, username and a password of at least 6 characters"); return@setOnClickListener
                }
                val r = roles[role.selectedItemPosition]
                dlg.dismiss()
                if (u == null) call { RetrofitClient.apiService.createUser(mapOf("username" to username.text.toString().trim(), "email" to email.text.toString().trim(),
                    "password" to password.text.toString(), "full_name" to name.text.toString().trim(), "role" to r)) }
                else call { RetrofitClient.apiService.updateUser(u.id, mapOf("full_name" to name.text.toString().trim(), "email" to email.text.toString().trim(), "role" to r, "is_active" to active.isChecked)) }
            }
        }
        dlg.show()
    }

    private fun announce() {
        val title = EditText(this).apply { hint = "Title *"; maxLines = 1 }
        val msg = EditText(this).apply { hint = "Message *"; minLines = 3 }
        AlertDialog.Builder(this).setTitle("Announce to all parents")
            .setView(LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0); addView(title); addView(msg) })
            .setNegativeButton("Cancel", null).setNeutralButton("Delete old") { _, _ -> deleteAnnouncements() }.setPositiveButton("Publish") { _, _ ->
                if (title.text.isBlank() || msg.text.isBlank()) { toast("Title and message are required"); return@setPositiveButton }
                call { RetrofitClient.apiService.publishAnnouncement(mapOf("title" to title.text.toString(), "message" to msg.text.toString())) }
                toast("Published - parents see it in their app")
            }.show()
    }

    private fun deleteAnnouncements() {
        lifecycleScope.launch {
            val list = try { RetrofitClient.apiService.getAnnouncements().body().orEmpty() } catch (e: Exception) { toast("No connection"); return@launch }
            if (list.isEmpty()) { toast("Nothing published yet"); return@launch }
            AlertDialog.Builder(this@UserManagementActivity).setTitle("Delete which announcement?")
                .setItems(list.map { it.title }.toTypedArray()) { _, i -> call { RetrofitClient.apiService.deleteAnnouncement(list[i].id) } }
                .setNegativeButton("Cancel", null).show()
        }
    }

    private fun resetPassword(u: AppUser) {
        val pw = EditText(this).apply { hint = "New password (min 6 characters)"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        AlertDialog.Builder(this).setTitle("Reset password: ${u.username}").setView(LinearLayout(this).apply { setPadding(dp(20), dp(8), dp(20), 0); addView(pw) })
            .setNegativeButton("Cancel", null).setPositiveButton("Update") { _, _ ->
                if (pw.text.length < 6) { toast("At least 6 characters"); return@setPositiveButton }
                call { RetrofitClient.apiService.resetUserPassword(u.id, mapOf("new_password" to pw.text.toString())) }
            }.show()
    }

    private fun linkChildren(u: AppUser) {
        lifecycleScope.launch {
            val linked = try { RetrofitClient.apiService.getParentLinks(u.id).body().orEmpty() } catch (e: Exception) { toast("No connection"); return@launch }
            val students = withContext(Dispatchers.IO) { AppDatabase.getDatabase(this@UserManagementActivity).appDao().getAllStudents().filter { it.serverId != null } }
            val checked = BooleanArray(students.size) { i -> linked.any { it.name.trim().equals(students[i].name.trim(), true) } }
            AlertDialog.Builder(this@UserManagementActivity).setTitle("Children of ${u.fullName}")
                .setMultiChoiceItems(students.map { "${it.name} (${it.rollNumber})" }.toTypedArray(), checked) { _, i, on -> checked[i] = on }
                .setNegativeButton("Cancel", null).setPositiveButton("Save") { _, _ ->
                    // keep links to children from other years that this year's list does not show
                    val keep = linked.filter { l -> students.none { it.name.trim().equals(l.name.trim(), true) } }.map { it.studentId }
                    val ids = students.filterIndexed { i, _ -> checked[i] }.mapNotNull { it.serverId } + keep
                    call { RetrofitClient.apiService.setParentLinks(u.id, mapOf("student_ids" to ids)) }
                }.show()
        }
    }
}
