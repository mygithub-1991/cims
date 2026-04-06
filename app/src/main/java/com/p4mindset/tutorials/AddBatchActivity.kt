package com.p4mindset.tutorials

import android.os.Bundle
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.p4mindset.tutorials.sync.AutoSyncManager
import kotlinx.coroutines.launch

class AddBatchActivity : AppCompatActivity() {

    private var selectedTeacherId: Int = -1
    private lateinit var teachersList: List<Teacher>
    private var editMode = false
    private var batchId: Int = 0
    private var existingBatch: Batch? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_batch)

        // Setup toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        // Check if in edit mode
        editMode = intent.getBooleanExtra("EDIT_MODE", false)
        batchId = intent.getIntExtra("BATCH_ID", 0)

        val etName = findViewById<EditText>(R.id.etBatchName)
        val etTime = findViewById<EditText>(R.id.etBatchTime)
        val spinner = findViewById<Spinner>(R.id.spinnerTeachers)
        val btnSave = findViewById<Button>(R.id.btnSaveBatch)

        // Update button text and toolbar title based on mode
        btnSave.text = if (editMode) "Update Batch" else "Save Batch"
        supportActionBar?.title = if (editMode) "Edit Batch" else "Add Batch"

        // Load teachers into spinner
        lifecycleScope.launch {
            teachersList = AppDatabase.getDatabase(this@AddBatchActivity).appDao().getAllTeachers()
            if (teachersList.isEmpty()) {
                ToastHelper.warning(this@AddBatchActivity, "Please add a teacher first")
                finish()
                return@launch
            }

            val teacherNames = teachersList.map { it.name }
            val adapter = ArrayAdapter(this@AddBatchActivity, android.R.layout.simple_spinner_item, teacherNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter

            // Load existing batch data if in edit mode
            if (editMode && batchId > 0) {
                existingBatch = AppDatabase.getDatabase(this@AddBatchActivity).appDao().getBatchById(batchId)
                existingBatch?.let { batch ->
                    etName.setText(batch.name)
                    etTime.setText(batch.time)

                    // Set selected teacher - post to ensure adapter is ready
                    spinner.post {
                        val teacherIndex = teachersList.indexOfFirst { it.id == batch.teacherId }
                        if (teacherIndex >= 0) {
                            spinner.setSelection(teacherIndex)
                            selectedTeacherId = teachersList[teacherIndex].id
                        }
                    }
                }
            }
        }

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                selectedTeacherId = teachersList[position].id
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedTeacherId = -1
            }
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString()
            val time = etTime.text.toString()

            if (name.isNotEmpty() && time.isNotEmpty() && selectedTeacherId != -1) {
                lifecycleScope.launch {
                    if (editMode && existingBatch != null) {
                        // Update existing batch (updates still go to local DB first)
                        val updatedBatch = existingBatch!!.copy(
                            name = name,
                            time = time,
                            teacherId = selectedTeacherId,
                            updatedAt = System.currentTimeMillis(),
                            syncPending = true // Mark for sync
                        )
                        AppDatabase.getDatabase(this@AddBatchActivity).appDao().updateBatch(updatedBatch)
                        ToastHelper.success(this@AddBatchActivity, "Batch updated successfully")

                        // Trigger sync for updates
                        AutoSyncManager.triggerSyncInBackground(this@AddBatchActivity)
                    } else {
                        // Add new batch - Use API-first strategy
                        val batch = Batch(
                            name = name,
                            time = time,
                            teacherId = selectedTeacherId
                        )

                        val result = com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.saveBatch(
                            this@AddBatchActivity,
                            batch
                        )

                        when (result) {
                            is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedAndSynced -> {
                                ToastHelper.success(this@AddBatchActivity, "Batch saved to server")
                            }
                            is com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult.SavedLocally -> {
                                ToastHelper.success(this@AddBatchActivity, "Batch saved locally. Will sync when online.")
                            }
                        }
                    }

                    finish()
                }
            } else {
                ToastHelper.error(this, "Please fill all fields")
            }
        }
    }
}
