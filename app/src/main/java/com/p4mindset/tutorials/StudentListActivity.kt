package com.p4mindset.tutorials

import com.p4mindset.tutorials.utils.toRupees
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.p4mindset.tutorials.presentation.student.StudentListUiState
import com.p4mindset.tutorials.presentation.student.StudentListViewModel
import com.p4mindset.tutorials.utils.NetworkStatusBanner
import com.p4mindset.tutorials.utils.NetworkStatusHelper
import dagger.hilt.android.AndroidEntryPoint

/**
 * StudentListActivity - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - State management (survives rotation)
 * - Business logic separation
 * - Testable code
 * - Cleaner architecture
 */
@AndroidEntryPoint
class StudentListActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "students"

    // ViewModel injected by Hilt
    private val viewModel: StudentListViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var searchView: SearchView
    private lateinit var spinnerBatchFilter: android.widget.Spinner
    private lateinit var tvStudentCount: android.widget.TextView
    private var batchFilterIds: List<Int?> = listOf(null)
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var networkStatusBanner: NetworkStatusBanner
    private lateinit var networkStatusHelper: NetworkStatusHelper
    private lateinit var adapter: StudentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_list_with_drawer)

        // Setup navigation drawer with page title
        setupNavigationDrawer(R.id.toolbar, "Students")

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewStudents)
        emptyState = findViewById(R.id.emptyState)
        loadingIndicator = findViewById<ProgressBar>(R.id.progressBar) ?: ProgressBar(this)
        searchView = findViewById(R.id.searchView)
        spinnerBatchFilter = findViewById(R.id.spinnerBatchFilter)
        findViewById<android.widget.CheckBox>(R.id.cbShowCancelled).setOnCheckedChangeListener { _, checked -> viewModel.setShowCancelled(checked) }
        findViewById<android.widget.CheckBox>(R.id.cbPendingOnly).setOnCheckedChangeListener { _, checked -> viewModel.setPendingOnly(checked) }
        val spinnerSchool = findViewById<android.widget.Spinner>(R.id.spinnerSchoolFilter)
        var schoolIds: List<Int?> = listOf(null)
        viewModel.schools.observe(this) { schools ->
            schoolIds = listOf<Int?>(null) + schools.map { it.id }
            spinnerSchool.adapter = android.widget.ArrayAdapter(
                this, android.R.layout.simple_spinner_dropdown_item, listOf("All schools") + schools.map { it.schoolName }
            )
            spinnerSchool.setSelection(schoolIds.indexOf(viewModel.schoolFilterId).coerceAtLeast(0), false)
        }
        spinnerSchool.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.setSchoolFilter(schoolIds.getOrNull(position))
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
        viewModel.loadSchools()

        // filters live in a panel that opens on demand, so the list gets the screen
        val panel = findViewById<View>(R.id.layoutFilters)
        val toggle = findViewById<android.widget.TextView>(R.id.tvFilterToggle)
        fun refreshToggle() {
            val n = listOf(viewModel.showCancelled, viewModel.pendingOnly, viewModel.schoolFilterId != null, viewModel.batchFilterId != null).count { it }
            toggle.text = "Filters" + (if (n > 0) " ($n)" else "") + (if (panel.visibility == View.VISIBLE) " ▴" else " ▾")
        }
        toggle.setOnClickListener {
            panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            refreshToggle()
        }
        viewModel.students.observe(this) { refreshToggle() }
        tvStudentCount = findViewById(R.id.tvStudentCount)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        networkStatusBanner = findViewById(R.id.networkStatusBanner)
        networkStatusHelper = NetworkStatusHelper(this, networkStatusBanner)
        recyclerView.layoutManager = LinearLayoutManager(this)

        // Setup observers FIRST before any data loading
        setupObservers()
        setupSearchView()
        setupBatchFilter()
        setupPullToRefresh()

        // Load data AFTER observers are set up
        android.util.Log.d("StudentListActivity", "onCreate: About to call ensureDataLoaded")
        viewModel.ensureDataLoaded()
        android.util.Log.d("StudentListActivity", "onCreate: Called ensureDataLoaded")

        if (!com.p4mindset.tutorials.auth.Access.can(this, "students", true)) findViewById<FloatingActionButton>(R.id.fabAddStudent).visibility = android.view.View.GONE
        findViewById<FloatingActionButton>(R.id.fabAddStudent).setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }

        findViewById<Button>(R.id.btnAddFirstStudent).setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }
    }

    /**
     * Setup LiveData observers - Heart of MVVM pattern
     */
    private fun setupObservers() {
        android.util.Log.d("StudentListActivity", "setupObservers: Setting up observers")

        // Observe UI state changes
        viewModel.uiState.observe(this) { state ->
            android.util.Log.d("StudentListActivity", "uiState changed: $state")
            when (state) {
                is StudentListUiState.Loading -> showLoading()
                is StudentListUiState.Success -> showSuccess()
                is StudentListUiState.Empty -> showEmpty()
                is StudentListUiState.Error -> showError(state.message)
            }
        }

        // Observe students data changes
        viewModel.students.observe(this) { students: List<StudentWithFees> ->
            android.util.Log.d("StudentListActivity", "students changed: ${students.size} students")
            tvStudentCount.text = "Total students: ${students.size}"
            updateRecyclerView(students)
        }
    }

    /** Batch dropdown ("All batches" + each batch); works together with the search box. */
    private fun setupBatchFilter() {
        viewModel.batches.observe(this) { batches ->
            batchFilterIds = listOf<Int?>(null) + batches.map { it.id }
            val names = listOf("All batches") + batches.map { it.name }
            spinnerBatchFilter.adapter = android.widget.ArrayAdapter(
                this, android.R.layout.simple_spinner_dropdown_item, names
            )
            spinnerBatchFilter.setSelection(batchFilterIds.indexOf(viewModel.batchFilterId).coerceAtLeast(0), false)
        }
        spinnerBatchFilter.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.setBatchFilter(batchFilterIds.getOrNull(position))
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun showLoading() {
        recyclerView.visibility = View.GONE
        emptyState.visibility = View.GONE
        loadingIndicator.visibility = View.VISIBLE
    }

    private fun showSuccess() {
        loadingIndicator.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        emptyState.visibility = View.GONE
    }

    private fun showEmpty() {
        loadingIndicator.visibility = View.GONE
        recyclerView.visibility = View.GONE
        emptyState.visibility = View.VISIBLE
    }

    private fun showError(message: String) {
        loadingIndicator.visibility = View.GONE
        ToastHelper.error(this, message)
    }

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                // Delegate to ViewModel - no business logic in Activity!
                viewModel.searchStudents(newText ?: "")
                return true
            }
        })
    }

    private fun setupPullToRefresh() {
        swipeRefreshLayout.setColorSchemeResources(
            R.color.primaryColor,
            R.color.secondaryColor,
            R.color.primaryDarkColor
        )

        swipeRefreshLayout.setOnRefreshListener {
            // Delegate to ViewModel
            viewModel.refresh()
            swipeRefreshLayout.isRefreshing = false
            ToastHelper.success(this, "Data refreshed")
        }
    }

    override fun onResume() {
        super.onResume()
        networkStatusHelper.startMonitoring()
        // Reload data when returning from other screens
        viewModel.loadBatches()
        viewModel.loadStudents()
    }

    override fun onDataSynced() {
        viewModel.loadStudents()
    }

    override fun onPause() {
        super.onPause()
        networkStatusHelper.stopMonitoring()
    }

    private fun updateRecyclerView(students: List<StudentWithFees>) {
        if (students.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
            adapter = StudentAdapter(students) { studentWithFees, action ->
                when (action) {
                    "promote" -> showPromoteDialog(studentWithFees.student)
                    "edit" -> editStudent(studentWithFees.student)
                    "delete" -> startDelete(studentWithFees)
                    "reinstate" -> confirmReinstate(studentWithFees.student)
                    "view" -> DetailActivity.open(this, "student", studentWithFees.student.id)
                }
            }
            recyclerView.adapter = adapter
        }
    }

    /** Promote dialog: pick the target year + batch; fees/payment details are pre-filled from this year. */
    private fun showPromoteDialog(student: Student) {
        val view = layoutInflater.inflate(R.layout.dialog_promote_student, null)
        val spYear = view.findViewById<android.widget.Spinner>(R.id.spPromoteYear)
        val spBatch = view.findViewById<android.widget.Spinner>(R.id.spPromoteBatch)
        val btnCopy = view.findViewById<Button>(R.id.btnCopyBatches)
        val etRoll = view.findViewById<android.widget.EditText>(R.id.etPromoteRoll)
        val etFees = view.findViewById<android.widget.EditText>(R.id.etPromoteFees)
        val spMode = view.findViewById<android.widget.Spinner>(R.id.spPromoteMode)
        val spInst = view.findViewById<android.widget.Spinner>(R.id.spPromoteInstallment)
        view.findViewById<android.widget.TextView>(R.id.tvPromoteInfo).text =
            "${student.name} (${student.academicYear}) \u2192 new admission in the chosen year. " +
            "Details are copied from this year; change what is different."

        val fromYear = student.academicYear
        val years = com.p4mindset.tutorials.utils.AcademicYear.allYears(this).filter { it != fromYear }
        if (years.isEmpty()) {
            ToastHelper.error(this, "No other academic year available")
            return
        }
        val modes = listOf("Installments", "One-time")
        val installments = listOf("Monthly", "Quarterly", "Half-yearly")
        fun adapter(items: List<String>) = android.widget.ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)

        spYear.adapter = adapter(years)
        spYear.setSelection(years.indexOfFirst { it > fromYear }.coerceAtLeast(0))
        spMode.adapter = adapter(modes)
        spMode.setSelection(modes.indexOf(student.paymentMode).coerceAtLeast(0))
        spInst.adapter = adapter(installments)
        spInst.setSelection(installments.indexOf(student.installmentType).coerceAtLeast(0))
        etRoll.setText(student.rollNumber)
        etFees.setText(String.format(java.util.Locale.US, "%.0f", student.totalFees))

        var batches: List<Batch> = emptyList()
        var currentBatchName: String? = null
        viewModel.loadBatchesForYear(fromYear) { l -> currentBatchName = l.firstOrNull { it.id == student.batchId }?.name }
        fun loadBatches() {
            val year = years[spYear.selectedItemPosition]
            viewModel.loadBatchesForYear(year) { list ->
                batches = list
                // placeholder first so no batch is picked silently; pre-select the student's own batch by name
                spBatch.adapter = adapter(listOf("-- Select batch --") + list.map { it.name })
                spBatch.setSelection(list.indexOfFirst { it.name == currentBatchName } + 1)
                btnCopy.visibility = if (list.none { it.name == currentBatchName }) View.VISIBLE else View.GONE
                btnCopy.text = "Create this student's batch in $year"
            }
        }
        spYear.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, v: View?, position: Int, id: Long) = loadBatches()
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
        btnCopy.setOnClickListener {
            viewModel.copyBatches(fromYear, years[spYear.selectedItemPosition], student.batchId) { loadBatches() }
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Promote student")
            .setView(view)
            .setPositiveButton("Promote", null)
            .setNegativeButton("Cancel", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val toYear = years[spYear.selectedItemPosition]
                val batch = batches.getOrNull(spBatch.selectedItemPosition - 1)
                val fees = etFees.text.toString().toDoubleOrNull()
                val roll = etRoll.text.toString().trim()
                when {
                    batch == null -> ToastHelper.error(this, "Choose a batch (or create this student's batch first)")
                    fees == null || fees <= 0 -> ToastHelper.error(this, "Enter the total fees")
                    roll.isEmpty() -> ToastHelper.error(this, "Enter a roll number")
                    else -> {
                        val mode = modes[spMode.selectedItemPosition]
                        val inst = if (mode == "Installments") installments[spInst.selectedItemPosition] else null
                        viewModel.promoteStudent(student, toYear, batch.id, roll, fees, mode, inst) { error ->
                            if (error != null) {
                                ToastHelper.error(this, error)
                            } else {
                                dialog.dismiss()
                                ToastHelper.success(this, "${student.name} promoted to $toYear")
                                com.p4mindset.tutorials.sync.AutoSyncManager.triggerSyncInBackground(this)
                                com.p4mindset.tutorials.utils.AcademicYear.select(this, toYear)
                            }
                        }
                    }
                }
            }
        }
        dialog.show()
    }

    private fun editStudent(student: Student) {
        val intent = Intent(this, AddStudentActivity::class.java)
        intent.putExtra("STUDENT_ID", student.id)
        intent.putExtra("EDIT_MODE", true)
        startActivity(intent)
    }

    /** A student with fee records is cancelled (money kept), never deleted. */
    private fun startDelete(item: StudentWithFees) {
        viewModel.liveFeeCount(item.student.id) { n ->
            if (n > 0) showCancelDialog(item) else confirmDelete(item.student)
        }
    }

    private fun confirmReinstate(student: Student) {
        AlertDialog.Builder(this)
            .setTitle("Reinstate ${student.name}?")
            .setMessage("A refund already given stays on record.")
            .setPositiveButton("Reinstate") { _, _ ->
                viewModel.reinstateAdmission(student.id) { error ->
                    if (error == null) {
                        ToastHelper.success(this, "Admission reinstated")
                        com.p4mindset.tutorials.sync.AutoSyncManager.triggerSyncInBackground(this)
                    } else ToastHelper.error(this, error)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCancelDialog(item: StudentWithFees) {
        val student = item.student
        val dp = resources.displayMetrics.density
        fun field(hint: String, number: Boolean = false) = android.widget.EditText(this).apply {
            this.hint = hint
            inputType = if (number) android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                        else android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            filters = arrayOf(android.text.InputFilter.LengthFilter(500))
        }
        val etReason = field("Reason for cancelling (required)")
        val etRefund = field("Refund amount (0 = no refund)", number = true)
        val modes = listOf("Cash", "UPI", "Cheque", "Bank Transfer")
        val spMode = android.widget.Spinner(this).apply {
            adapter = android.widget.ArrayAdapter(this@StudentListActivity, android.R.layout.simple_spinner_dropdown_item, modes)
        }
        val etRefundReason = field("Why is a refund being given? (required)")
        val etRef = field("Reference (UPI / cheque no.)")
        val refundBox = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            visibility = View.GONE
            addView(spMode); addView(etRefundReason); addView(etRef)
        }
        etRefund.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                refundBox.visibility = if ((s.toString().toDoubleOrNull() ?: 0.0) > 0) View.VISIBLE else View.GONE
            }
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })
        val body = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding((20 * dp).toInt(), 0, (20 * dp).toInt(), 0)
            addView(etReason); addView(etRefund); addView(refundBox)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Cancel admission: ${student.name}")
            .setMessage("Paid so far: ₹${String.format("%.0f", item.paidFees)}. Fees already paid are kept (non-refundable) and the unpaid balance is written off. Enter a refund only for an approved exception.")
            .setView(android.widget.ScrollView(this).apply { addView(body) })
            .setPositiveButton("Cancel admission", null)
            .setNegativeButton("Back", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = etReason.text.toString().trim()
                if (reason.isEmpty()) { etReason.error = "Enter a reason"; return@setOnClickListener }
                val refund = etRefund.text.toString().toDoubleOrNull() ?: 0.0
                viewModel.cancelAdmission(
                    student, reason, refund, modes[spMode.selectedItemPosition],
                    etRefundReason.text.toString().trim(), etRef.text.toString().trim()
                ) { error ->
                    if (error == null) {
                        dialog.dismiss()
                        ToastHelper.success(this, "Admission cancelled")
                        com.p4mindset.tutorials.sync.AutoSyncManager.triggerSyncInBackground(this)
                    } else ToastHelper.error(this, error)
                }
            }
        }
        dialog.show()
    }

    private fun confirmDelete(student: Student) {
        val reason = android.widget.EditText(this).apply {
            hint = "Reason for deleting (required)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            filters = arrayOf(android.text.InputFilter.LengthFilter(500))
        }
        val pad = (20 * resources.displayMetrics.density).toInt()
        val box = android.widget.FrameLayout(this).apply { setPadding(pad, 0, pad, 0); addView(reason) }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Delete ${student.name}?")
            .setMessage("A student with fee records cannot be deleted. Deleted students can be recovered from the Recovery section.")
            .setView(box)
            .setPositiveButton("Delete", null)
            .setNegativeButton("Cancel", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val text = reason.text.toString().trim()
                if (text.isEmpty()) { reason.error = "Enter a reason"; return@setOnClickListener }
                viewModel.deleteStudent(student.id, text) { error ->
                    if (error == null) {
                        dialog.dismiss()
                        ToastHelper.success(this, "Student deleted successfully")
                        com.p4mindset.tutorials.sync.AutoSyncManager.triggerSyncInBackground(this)
                    } else {
                        ToastHelper.error(this, error)
                    }
                }
            }
        }
        dialog.show()
    }

    class StudentAdapter(
        private val students: List<StudentWithFees>,
        private val onAction: (StudentWithFees, String) -> Unit
    ) : RecyclerView.Adapter<StudentAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(android.R.id.text1)
            val roll: TextView = view.findViewById(android.R.id.text2)
            val btnPromote: ImageButton = view.findViewById(R.id.btnPromote)
            val btnEdit: ImageButton = view.findViewById(R.id.btnEdit)
            val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_student, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val studentWithFees = students[position]
            val student = studentWithFees.student
            holder.name.text = student.name

            // Show paid fees vs total fees with payment status
            val paidAmount = studentWithFees.paidFees.toRupees()
            val totalAmount = student.totalFees.toRupees()
            val paymentStatus = if (studentWithFees.isFullyPaid) "✓" else "⚠"
            holder.roll.text = "Roll: ${student.rollNumber} | $paymentStatus Paid: $paidAmount / $totalAmount"

            val cancelled = student.cancelledAt != null
            val actionVis = if (cancelled) View.GONE else View.VISIBLE
            holder.btnPromote.visibility = actionVis
            holder.btnEdit.visibility = actionVis
            holder.btnDelete.visibility = actionVis
            if (cancelled) {
                holder.name.text = student.name + " (Cancelled)"
                holder.roll.text = "Roll: ${student.rollNumber} | Paid: $paidAmount | tap to view"
            }
            holder.itemView.setOnClickListener { onAction(studentWithFees, "view") }

            holder.btnPromote.setOnClickListener {
                onAction(studentWithFees, "promote")
            }

            holder.btnEdit.setOnClickListener {
                onAction(studentWithFees, "edit")
            }

            holder.btnDelete.setOnClickListener {
                onAction(studentWithFees, "delete")
            }
        }

        override fun getItemCount() = students.size
    }
}
