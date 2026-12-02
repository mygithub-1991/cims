package com.p4mindset.tutorials.utils

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.result.ActivityResultLauncher
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.p4mindset.tutorials.ToastHelper

/**
 * Helper class to pick contacts from phone's contact list
 * Handles permission requests and contact picking
 */
class ContactPickerHelper(
    private val activity: Activity,
    private val contactPickerLauncher: ActivityResultLauncher<Intent>,
    private val permissionLauncher: ActivityResultLauncher<String>
) {

    companion object {
        const val REQUEST_CODE_READ_CONTACTS = 100
    }

    /**
     * Check permission and launch contact picker
     */
    fun pickContact() {
        if (hasContactsPermission()) {
            launchContactPicker()
        } else {
            requestContactsPermission()
        }
    }

    /**
     * Check if READ_CONTACTS permission is granted
     */
    private fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Request READ_CONTACTS permission
     */
    private fun requestContactsPermission() {
        if (ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.READ_CONTACTS
            )
        ) {
            ToastHelper.info(activity, "Contact permission needed to pick contacts")
        }
        permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
    }

    /**
     * Launch system contact picker
     */
    fun launchContactPicker() {
        val intent = Intent(Intent.ACTION_PICK).apply {
            type = ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE
        }
        contactPickerLauncher.launch(intent)
    }

    /**
     * Extract phone number from contact URI
     */
    fun getPhoneNumberFromUri(uri: Uri): String? {
        var phoneNumber: String? = null
        var cursor: Cursor? = null

        try {
            cursor = activity.contentResolver.query(
                uri,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                null,
                null,
                null
            )

            cursor?.let {
                if (it.moveToFirst()) {
                    val columnIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    if (columnIndex >= 0) {
                        phoneNumber = it.getString(columnIndex)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            ToastHelper.error(activity, "Failed to read contact")
        } finally {
            cursor?.close()
        }

        return phoneNumber?.replace("\\s+".toRegex(), "") // Remove spaces
    }

    /**
     * Handle permission result
     */
    fun handlePermissionResult(isGranted: Boolean) {
        if (isGranted) {
            launchContactPicker()
        } else {
            ToastHelper.warning(activity, "Contact permission denied")
        }
    }
}
