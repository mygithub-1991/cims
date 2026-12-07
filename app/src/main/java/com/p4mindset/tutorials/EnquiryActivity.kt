package com.p4mindset.tutorials

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.p4mindset.tutorials.api.EnquiryApi
import com.p4mindset.tutorials.api.RetrofitClient
import com.p4mindset.tutorials.utils.AcademicYear
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// shortcut: online-only (no Room copy / offline sync), upgrade if reception needs enquiries without internet.
/** Enquiry pipeline: new -> contacted -> visited -> offer_given -> converted | lost. */
class EnquiryActivity : BaseNavigationActivity() {
    override val favoriteKey: String? = "enquiries"

    private val statuses = listOf("all", "new", "contacted", "visited", "offer_given", "converted", "lost")
    private val sources = listOf("Walk-in", "Phone call", "Referral", "Social media", "Poster / hoarding", "Other")
    private val lostReasons = listOf("Fees too high", "Location", "Timing", "Joined elsewhere", "Not interested", "Other")
    private val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private lateinit var content: LinearLayout
    private lateinit var searchView: androidx.appcompat.widget.SearchView
    private lateinit var spStatus: Spinner
    private lateinit var cbDue: CheckBox
    private var pendingConvert: EnquiryApi? = null

    private val convertLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val e = pendingConvert ?: return@registerForActivityResult
        pendingConvert = null
        if (r.resultCode == RESULT_OK) update(e.id, mapOf("status" to "converted"))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_page)
        setupNavigationDrawer(R.id.toolbar, "Enquiries")
        content = findViewById(R.id.content)
        val top = findViewById<LinearLayout>(R.id.top)
        // same header as Fee History: SearchView, then a "Filter by:" row on a card-coloured bar
        top.setPadding(0, 0, 0, 0)
        val bar = ContextCompat.getColor(this, R.color.card_background)
        searchView = androidx.appcompat.widget.SearchView(this).apply {
            setIconifiedByDefault(false); queryHint = "Search by child name or phone..."; setBackgroundColor(bar); elevation = dp(2).toFloat()
        }
        spStatus = Spinner(this).apply { adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, statuses.map { it.replace('_', ' ') }) }
        cbDue = CheckBox(this).apply { text = "Due" }
        top.addView(searchView)
        top.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL
            setBackgroundColor(bar); elevation = dp(2).toFloat()
            setPadding(dp(16), dp(16), dp(16), dp(16))
            addView(TextView(context).apply {
                text = "Filter by: "; setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD))
                setTextColor(ContextCompat.getColor(context, R.color.secondaryTextColor)); setPadding(0, 0, dp(8), 0)
            })
            addView(spStatus, LinearLayout.LayoutParams(0, -2, 1f))
            addView(cbDue)
        })
        val reload = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = load()
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        spStatus.onItemSelectedListener = reload
        cbDue.setOnCheckedChangeListener { _, _ -> load() }
        searchView.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(q: String?) = false.also { load() }
            override fun onQueryTextChange(q: String?) = false.also { load() }
        })
        findViewById<FloatingActionButton>(R.id.fab).apply { visibility = View.VISIBLE; backgroundTintList = android.content.res.ColorStateList.valueOf(ContextCompat.getColor(context, R.color.secondaryColor)); imageTintList = android.content.res.ColorStateList.valueOf(0xFFFFFFFF.toInt()); setOnClickListener { form(null) } }
    }

    override fun onDataSynced() = load()
    override fun onResume() { super.onResume(); load() }

    private fun load() {
        if (!::content.isInitialized) return
        lifecycleScope.launch {
            try {
                val st = statuses[spStatus.selectedItemPosition].takeIf { it != "all" }
                val q = searchView.query.toString().trim().takeIf { it.isNotEmpty() }
                val r = RetrofitClient.apiService.getEnquiries(AcademicYear.selected, st, q, cbDue.isChecked)
                if (!r.isSuccessful) { show(emptyList(), "Could not load (${r.code()})"); return@launch }
                show(r.body().orEmpty().map { it.blanksToNull() }, null)
            } catch (e: Exception) { show(emptyList(), "No connection - enquiries need internet") }
        }
    }

    // the form sends '' for empty fields; show them as absent instead of a bare label
    private fun EnquiryApi.blanksToNull() = copy(
        parentName = parentName?.ifBlank { null }, className = className?.ifBlank { null }, schoolName = schoolName?.ifBlank { null },
        source = source?.ifBlank { null }, referredBy = referredBy?.ifBlank { null }, notes = notes?.ifBlank { null }
    )

    private fun show(list: List<EnquiryApi>, error: String?) {
        content.removeAllViews()
        val gray = ContextCompat.getColor(this, R.color.textColorLight)
        if (list.isEmpty()) content.addView(TextView(this).apply { text = error ?: "No enquiries"; setTextColor(gray); setPadding(dp(8), dp(24), dp(8), 0) })
        val now = System.currentTimeMillis()
        list.forEach { e ->
            val overdue = e.nextFollowup != null && e.nextFollowup < now && e.status !in listOf("converted", "lost")
            content.addView(com.google.android.material.card.MaterialCardView(this).apply {
                radius = resources.getDimension(R.dimen.card_corner_radius); cardElevation = resources.getDimension(R.dimen.card_elevation)
                setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_background))
                isClickable = true; isFocusable = true
                setOnClickListener { detail(e) }
                addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(12))
                addView(TextView(context).apply { text = e.childName; textSize = 17f; setTextColor(ContextCompat.getColor(context, R.color.secondaryTextColor)); setTypeface(typeface, android.graphics.Typeface.BOLD) })
                addView(TextView(context).apply { text = "Phone: " + e.contactNumber; textSize = 13f; setTextColor(gray) })
                addView(TextView(context).apply {
                    text = e.status.replace('_', ' ').uppercase() + (e.className?.let { "  ·  Class $it" } ?: "") +
                        (e.nextFollowup?.let { "  ·  follow up " + fmt.format(Date(it)) } ?: "")
                    textSize = 13f; setTextColor(if (overdue) 0xFFC62828.toInt() else gray)
                })
                })
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }
    }

    private fun detail(e: EnquiryApi) {
        val open = e.status != "converted"
        val actions = mutableListOf<Pair<String, () -> Unit>>()
        if (open) {
            actions += "Add follow-up" to { followUp(e) }
            if (e.status != "lost") actions += "Convert to admission" to { convert(e) }
            if (e.status != "lost") actions += "Mark lost" to { lost(e) }
            actions += "Edit" to { form(e) }
        }
        actions += "Delete" to {
            AlertDialog.Builder(this).setMessage("Delete this enquiry?").setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ -> call { RetrofitClient.apiService.deleteEnquiry(e.id) } }.show()
        }
        val msg = listOfNotNull(
            e.parentName?.let { "Parent: $it" }, e.schoolName?.let { "School: $it" }, e.source?.let { "Source: $it" },
            e.referredBy?.let { "Referred by: $it" },
            e.offerId?.let { "Offer: " + com.p4mindset.tutorials.utils.Offers.name(this, it) },
            e.lostReason?.let { "Lost because: $it" },
        ).joinToString("\n") + (e.notes?.takeIf { it.isNotBlank() }?.let { "\n\n$it" } ?: "")
        AlertDialog.Builder(this).setTitle(e.childName).setMessage(msg.ifBlank { "No more details" })
            .setPositiveButton("Actions") { _, _ ->
                AlertDialog.Builder(this).setItems(actions.map { it.first }.toTypedArray()) { _, i -> actions[i].second() }.show()
            }.setNegativeButton("Close", null).show()
    }

    private fun call(block: suspend () -> retrofit2.Response<*>) {
        lifecycleScope.launch {
            try {
                val r = block()
                if (!r.isSuccessful) toast("Failed: " + (r.errorBody()?.string() ?: r.code().toString()))
            } catch (e: Exception) { toast("No connection") }
            load()
        }
    }

    private fun update(id: Int, body: Map<String, Any?>) = call { RetrofitClient.apiService.updateEnquiry(id, body) }

    private fun pickDate(btn: Button, set: (Long?) -> Unit) {
        btn.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                val cal = Calendar.getInstance().apply { set(y, m, d, 10, 0, 0) }
                set(cal.timeInMillis); btn.text = "Follow-up: " + fmt.format(cal.time)
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }
    }

    private fun followUp(e: EnquiryApi) {
        val note = EditText(this).apply { hint = "What happened?"; minLines = 2 }
        var next: Long? = null
        val btn = Button(this).apply { text = "Next follow-up (optional)" }
        pickDate(btn) { next = it }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0); addView(note); addView(btn) }
        AlertDialog.Builder(this).setTitle("Follow-up").setView(box).setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                if (note.text.isBlank()) { toast("Write a note"); return@setPositiveButton }
                call { RetrofitClient.apiService.addFollowUp(e.id, mapOf("note" to note.text.toString().trim(), "next_followup" to next)) }
            }.show()
    }

    private fun lost(e: EnquiryApi) {
        AlertDialog.Builder(this).setTitle("Why was it lost?").setItems(lostReasons.toTypedArray()) { _, i ->
            update(e.id, mapOf("status" to "lost", "lost_reason" to lostReasons[i]))
        }.show()
    }

    private fun convert(e: EnquiryApi) {
        pendingConvert = e
        convertLauncher.launch(android.content.Intent(this, AddStudentActivity::class.java)
            .putExtra("PREFILL_NAME", e.childName).putExtra("PREFILL_CONTACT", e.contactNumber)
            .putExtra("PREFILL_REF", e.referredBy ?: ""))
    }

    private fun form(e: EnquiryApi?) {
        fun et(h: String, v: String?, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply { hint = h; setText(v ?: ""); inputType = type; maxLines = 1 }
        val child = et("Child name *", e?.childName)
        val parent = et("Parent name", e?.parentName)
        val phone = et("Phone *", e?.contactNumber, InputType.TYPE_CLASS_PHONE)
        val cls = et("Class", e?.className)
        val school = et("School", e?.schoolName)
        val notes = et("Notes", null).apply { visibility = if (e == null) View.VISIBLE else View.GONE }
        val source = Spinner(this).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, sources)
            setSelection(sources.indexOf(e?.source).coerceAtLeast(0))
        }
        var next: Long? = e?.nextFollowup
        val btn = Button(this).apply { text = next?.let { "Follow-up: " + fmt.format(Date(it)) } ?: "Next follow-up date" }
        pickDate(btn) { next = it }
        // offer: admin master, linked here and carried into the admission
        val offers = com.p4mindset.tutorials.utils.Offers.cached(this).filter { it.isActive }
        val offerSp = Spinner(this).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf("-- No offer --") + offers.map { com.p4mindset.tutorials.utils.Offers.label(it) })
            setSelection(offers.indexOfFirst { it.id == e?.offerId } + 1)
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0)
            listOf(child, parent, phone, cls, school, source, offerSp, btn, notes).forEach { addView(it) }
        }
        val dlg = AlertDialog.Builder(this).setTitle(if (e == null) "New enquiry" else "Edit enquiry").setView(ScrollView(this).apply { addView(box) })
            .setNegativeButton("Cancel", null).setPositiveButton("Save", null).create()
        dlg.setOnShowListener {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (child.text.isBlank() || phone.text.isBlank()) { toast("Child name and phone are required"); return@setOnClickListener }
                val body = mutableMapOf<String, Any?>(
                    "child_name" to child.text.toString().trim(), "parent_name" to parent.text.toString().trim(),
                    "contact_number" to phone.text.toString().trim(), "class_name" to cls.text.toString().trim(),
                    "school_name" to school.text.toString().trim(), "source" to sources[source.selectedItemPosition],
                    "next_followup" to next, "offer_id" to offers.getOrNull(offerSp.selectedItemPosition - 1)?.id,
                )
                val save = {
                    dlg.dismiss()
                    if (e == null) {
                        body["academic_year"] = AcademicYear.selected
                        body["notes"] = notes.text.toString().trim()
                        call { RetrofitClient.apiService.createEnquiry(body) }
                    } else update(e.id, body)
                }
                // duplicate phone is a warning, never a block
                lifecycleScope.launch {
                    val dup = try {
                        RetrofitClient.apiService.checkEnquiryPhone(phone.text.toString().trim()).body()
                    } catch (x: Exception) { null }
                    val others = ((dup?.get("enquiries") ?: 0.0) - (if (e != null && e.contactNumber == phone.text.toString().trim()) 1 else 0)) + (dup?.get("students") ?: 0.0)
                    if (others > 0) {
                        AlertDialog.Builder(this@EnquiryActivity)
                            .setMessage("This number already exists (${(dup?.get("enquiries") ?: 0.0).toInt()} enquiries, ${(dup?.get("students") ?: 0.0).toInt()} students). Save anyway?")
                            .setNegativeButton("Back", null).setPositiveButton("Save anyway") { _, _ -> save() }.show()
                    } else save()
                }
            }
        }
        dlg.show()
    }
}
