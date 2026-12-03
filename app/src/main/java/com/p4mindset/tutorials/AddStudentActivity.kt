package com.p4mindset.tutorials

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputLayout
import com.p4mindset.tutorials.presentation.student.AddStudentUiState
import com.p4mindset.tutorials.presentation.student.AddStudentViewModel
import com.p4mindset.tutorials.utils.ContactPickerHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Activity for adding or editing a student - MVVM Pattern
 *
 * Now uses ViewModel for:
 * - Form validation
 * - Student save/update logic
 * - Loading state management
 * - Survives configuration changes
 */
@AndroidEntryPoint
class AddStudentActivity : AppCompatActivity() {

    // ViewModel injected by Hilt
    private val viewModel: AddStudentViewModel by viewModels()

    private var selectedBatchId: Int = -1
    private var selectedSchoolId: Int? = null
    private lateinit var batchesList: List<Batch>
    private lateinit var schoolsList: List<School>
    private var currentRollNumber: String = ""
    private var editMode = false
    private var studentId: Int = 0
    private var existingStudent: Student? = null
    private var selectedBoard: String? = null
    private lateinit var contactPickerHelper: ContactPickerHelper
    private var isProcessing = false

    // Contact picker launcher
    private val contactPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                contactPickerHelper.getPhoneNumberFromUri(uri)?.let { phoneNumber ->
                    findViewById<EditText>(R.id.etContact).setText(phoneNumber)
                }
            }
        }
    }

    // Permission launcher
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        contactPickerHelper.handlePermissionResult(isGranted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)

        // Setup Standalone Toolbar
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        editMode = intent.getBooleanExtra("EDIT_MODE", false)
        studentId = intent.getIntExtra("STUDENT_ID", 0)
        
        supportActionBar?.title = if (editMode) "Edit Student" else "New Admission"
        toolbar.setNavigationOnClickListener { finish() }

        // Initialize contact picker helper
        contactPickerHelper = ContactPickerHelper(this, contactPickerLauncher, permissionLauncher)

        val etRollNumber = findViewById<EditText>(R.id.etRollNumber)
        val etName = findViewById<EditText>(R.id.etName)
        val etContact = findViewById<EditText>(R.id.etContact)
        val contactInputLayout = findViewById<TextInputLayout>(R.id.tilContact)
        val etTotalFees = findViewById<EditText>(R.id.etTotalFees)
        val spinnerSchool = findViewById<Spinner>(R.id.spinnerSchool)
        val spinnerBatches = findViewById<Spinner>(R.id.spinnerBatches)
        val rgPaymentMode = findViewById<RadioGroup>(R.id.rgPaymentMode)
        val layoutInstallments = findViewById<View>(R.id.layoutInstallments)
        val spinnerInstallmentType = findViewById<Spinner>(R.id.spinnerInstallmentType)
        val etReferredBy = findViewById<EditText>(R.id.etReferredBy)
        val spinnerBoard = findViewById<Spinner>(R.id.spinnerBoard)
        val layoutCustomBoard = findViewById<View>(R.id.layoutCustomBoard)
        val etCustomBoard = findViewById<EditText>(R.id.etCustomBoard)
        val btnSave = findViewById<Button>(R.id.btnSaveStudent)

        btnSave.text = if (editMode) "Update Student" else "Complete Admission"
        etRollNumber.isEnabled = false

        // Setup observers BEFORE loading data
        setupObservers(btnSave, findViewById(R.id.progressBar))

        // Load student data via ViewModel
        if (editMode && studentId > 0) {
            viewModel.loadStudent(studentId)
        } else {
            viewModel.generateRollNumber()
            lifecycleScope.launch {
                val db = AppDatabase.getDatabase(this@AddStudentActivity)
                val count = db.appDao().getStudentCount()
                currentRollNumber = "P4${100 + count}"
                etRollNumber.setText(currentRollNumber)
            }
        }

        // Setup contact picker icon click
        contactInputLayout.setEndIconOnClickListener {
            contactPickerHelper.pickContact()
        }

        loadSchools(spinnerSchool)
        loadBatches(spinnerBatches)
        setupOffers(etTotalFees)
        // opened from an enquiry: pre-fill what we already know
        intent.getStringExtra("PREFILL_NAME")?.let { etName.setText(it) }
        intent.getStringExtra("PREFILL_CONTACT")?.let { etContact.setText(it) }
        intent.getStringExtra("PREFILL_REF")?.let { etReferredBy.setText(it) }
        setupInstallmentLogic(rgPaymentMode, layoutInstallments, spinnerInstallmentType)
        setupBoardLogic(spinnerBoard, layoutCustomBoard, etCustomBoard)

        btnSave.setOnClickListener {
            saveStudent(etName, etContact, etTotalFees, rgPaymentMode, spinnerInstallmentType, etReferredBy, spinnerBoard, etCustomBoard)
        }
    }

    /**
     * Setup LiveData observers for ViewModel state
     */
    private fun setupObservers(btnSave: Button, progressBar: ProgressBar) {
        // Observe UI state
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is AddStudentUiState.Loading -> {
                    isProcessing = true
                    btnSave.isEnabled = false
                    progressBar.visibility = View.VISIBLE
                }
                is AddStudentUiState.Loaded -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                }
                is AddStudentUiState.Saving -> {
                    isProcessing = true
                    btnSave.isEnabled = false
                    progressBar.visibility = View.VISIBLE
                }
                is AddStudentUiState.Saved -> {
                    isProcessing = false
                    ToastHelper.success(this, state.message)
                    setResult(RESULT_OK)
                    finish()
                }
                is AddStudentUiState.ValidationError -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
                is AddStudentUiState.Error -> {
                    isProcessing = false
                    btnSave.isEnabled = true
                    progressBar.visibility = View.GONE
                    ToastHelper.error(this, state.message)
                }
            }
        }

        // Observe student data (for edit mode)
        viewModel.studentData.observe(this) { student ->
            student?.let {
                existingStudent = it
                currentRollNumber = it.rollNumber

                findViewById<EditText>(R.id.etRollNumber).setText(currentRollNumber)
                findViewById<EditText>(R.id.etName).setText(it.name)
                findViewById<EditText>(R.id.etContact).setText(it.contactNumber)
                findViewById<EditText>(R.id.etTotalFees).setText((it.totalFees + it.discountAmount).toString())  // the field holds the LIST fee
                pendingOfferId = it.offerId
                applyPendingOffer()
                findViewById<EditText>(R.id.etReferredBy).setText(it.referredBy ?: "")

                val rgPaymentMode = findViewById<RadioGroup>(R.id.rgPaymentMode)
                if (it.paymentMode == "One-time") {
                    rgPaymentMode.check(R.id.rbOneTime)
                } else {
                    rgPaymentMode.check(R.id.rbInstallments)
                    findViewById<View>(R.id.layoutInstallments).visibility = View.VISIBLE
                }
                selectedBoard = it.board
                selectedBatchId = it.batchId
                selectedSchoolId = it.schoolId
            }
        }
    }

    private var offers: List<com.p4mindset.tutorials.api.OfferApi> = emptyList()
    private var selectedOffer: com.p4mindset.tutorials.api.OfferApi? = null
    private var pendingOfferId: Int? = null

    private fun applyPendingOffer() {
        val id = pendingOfferId ?: return
        val pos = offers.indexOfFirst { it.id == id }
        if (pos >= 0) { findViewById<Spinner>(R.id.spinnerOffer).setSelection(pos + 1); pendingOfferId = null }
    }

    /** list fee typed by the user, minus the chosen offer (percent / flat), shown live */
    private fun refreshOfferNet(etTotalFees: EditText) {
        val tv = findViewById<TextView>(R.id.tvOfferNet)
        val list = etTotalFees.text.toString().toDoubleOrNull()
        val offer = selectedOffer
        if (offer == null || list == null || offer.offerType == "perk") {
            tv.text = if (offer?.offerType == "perk") (offer.description ?: offer.name) else ""
            tv.visibility = if (tv.text.isEmpty()) View.GONE else View.VISIBLE
            return
        }
        val d = com.p4mindset.tutorials.utils.Offers.discount(list, offer)
        tv.text = "Discount \u20B9${d.toLong()} \u2192 Net \u20B9${(list - d).toLong()}"
        tv.visibility = View.VISIBLE
    }

    private fun setupOffers(etTotalFees: EditText) {
        val spinner = findViewById<Spinner>(R.id.spinnerOffer)
        fun show(list: List<com.p4mindset.tutorials.api.OfferApi>) {
            offers = list
            val names = listOf("-- No offer --") + list.map { com.p4mindset.tutorials.utils.Offers.label(it) }
            spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            applyPendingOffer()
        }
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                selectedOffer = if (pos > 0) offers.getOrNull(pos - 1) else null
                refreshOfferNet(etTotalFees)
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        etTotalFees.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) = refreshOfferNet(etTotalFees)
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        show(com.p4mindset.tutorials.utils.Offers.cached(this).filter { it.isActive })
        lifecycleScope.launch { show(com.p4mindset.tutorials.utils.Offers.load(this@AddStudentActivity).filter { it.isActive || it.id == pendingOfferId }) }
    }

    private fun loadSchools(spinner: Spinner) {
        lifecycleScope.launch {
            schoolsList = AppDatabase.getDatabase(this@AddStudentActivity).appDao().getAllSchools()
            val schoolNames = mutableListOf("-- Select School --")
            schoolNames.addAll(schoolsList.map { it.schoolName })
            val adapter = ArrayAdapter(this@AddStudentActivity, android.R.layout.simple_spinner_item, schoolNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    selectedSchoolId = if (pos > 0) schoolsList[pos - 1].id else null
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
    }

    private fun loadBatches(spinner: Spinner) {
        lifecycleScope.launch {
            batchesList = AppDatabase.getDatabase(this@AddStudentActivity).appDao().getAllBatches()
            if (batchesList.isEmpty()) {
                ToastHelper.warning(this@AddStudentActivity, "Please add a batch first")
                finish()
                return@launch
            }
            val adapter = ArrayAdapter(this@AddStudentActivity, android.R.layout.simple_spinner_item, batchesList.map { it.name })
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    selectedBatchId = batchesList[pos].id
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
    }

    private fun setupInstallmentLogic(rg: RadioGroup, layout: View, spinner: Spinner) {
        rg.setOnCheckedChangeListener { _, id ->
            layout.visibility = if (id == R.id.rbInstallments) View.VISIBLE else View.GONE
        }
        val types = listOf("Monthly", "Quarterly", "Half-yearly")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, types)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
    }

    private fun setupBoardLogic(spinner: Spinner, layout: View, @Suppress("UNUSED_PARAMETER") et: EditText) {
        val options = listOf("State Board", "ICSE", "CBSE", "Others")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                layout.visibility = if (options[pos] == "Others") View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
    }

    private fun saveStudent(etName: EditText, etContact: EditText, etTotalFees: EditText, rg: RadioGroup, spinnerInst: Spinner, etRef: EditText, spinnerBoard: Spinner, etCustomBoard: EditText) {
        if (isProcessing) return

        // Collect form data
        val name = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etName.text.toString())
        val contact = etContact.text.toString().trim()
        val listFee = etTotalFees.text.toString().trim()
        val discount = listFee.toDoubleOrNull()?.let { com.p4mindset.tutorials.utils.Offers.discount(it, selectedOffer) } ?: 0.0
        // the form field is the LIST fee; what we store as totalFees is the NET fee so revenue/refund maths is unchanged
        val feesStr = listFee.toDoubleOrNull()?.let { (it - discount).toString() } ?: listFee
        val referredBy = com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etRef.text.toString())
        val mode = if (rg.checkedRadioButtonId == R.id.rbOneTime) "One-time" else "Installments"
        val instType = if (mode == "Installments") spinnerInst.selectedItem.toString() else null
        val board = if (spinnerBoard.selectedItem.toString() == "Others") {
            com.p4mindset.tutorials.utils.ValidationUtils.sanitizeInput(etCustomBoard.text.toString())
        } else {
            spinnerBoard.selectedItem.toString()
        }

        // Delegate to ViewModel - validation and save logic now in ViewModel!
        viewModel.saveStudent(
            rollNumber = currentRollNumber,
            name = name,
            contact = contact,
            totalFees = feesStr,
            batchId = selectedBatchId,
            paymentMode = mode,
            installmentType = instType,
            referredBy = referredBy.ifEmpty { null },
            board = board,
            schoolId = selectedSchoolId,
            offerId = selectedOffer?.id,
            discountAmount = discount,
            existingStudent = existingStudent
        )
    }
}
