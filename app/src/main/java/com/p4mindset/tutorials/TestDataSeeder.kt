package com.p4mindset.tutorials

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Test data seeder for populating the database during testing phase
 * TODO: Remove this class before production release
 */
object TestDataSeeder {

    suspend fun seedDatabase(context: Context) = withContext(Dispatchers.IO) {
        val db = AppDatabase.getDatabase(context)
        val dao = db.appDao()

        // Check if database is already seeded
        val existingTeachers = dao.getAllTeachers()
        if (existingTeachers.isNotEmpty()) {
            return@withContext // Already seeded
        }

        // 1. Seed Teachers
        val teachers = listOf(
            Teacher(
                name = "Rajesh Kumar",
                subject = "Mathematics",
                contactNumber = "9876543210",
                salary = 35000.0,
                dateOfJoining = System.currentTimeMillis() - (90L * 24 * 60 * 60 * 1000) // 90 days ago
            ),
            Teacher(
                name = "Priya Sharma",
                subject = "Physics",
                contactNumber = "9876543211",
                salary = 32000.0,
                dateOfJoining = System.currentTimeMillis() - (60L * 24 * 60 * 60 * 1000) // 60 days ago
            ),
            Teacher(
                name = "Amit Patel",
                subject = "Chemistry",
                contactNumber = "9876543212",
                salary = 33000.0,
                dateOfJoining = System.currentTimeMillis() - (45L * 24 * 60 * 60 * 1000) // 45 days ago
            ),
            Teacher(
                name = "Sneha Desai",
                subject = "English",
                contactNumber = "9876543213",
                salary = 28000.0,
                dateOfJoining = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000) // 30 days ago
            )
        )

        teachers.forEach { dao.insertTeacher(it) }

        // Get inserted teachers with IDs
        val insertedTeachers = dao.getAllTeachers()

        // 2. Seed Batches
        val batches = listOf(
            Batch(
                name = "Mathematics 10th Grade",
                time = "08:00 AM - 10:00 AM",
                teacherId = insertedTeachers[0].id // Rajesh Kumar
            ),
            Batch(
                name = "Physics 12th Grade",
                time = "10:30 AM - 12:30 PM",
                teacherId = insertedTeachers[1].id // Priya Sharma
            ),
            Batch(
                name = "Chemistry 11th Grade",
                time = "02:00 PM - 04:00 PM",
                teacherId = insertedTeachers[2].id // Amit Patel
            ),
            Batch(
                name = "English Foundation",
                time = "05:00 PM - 06:30 PM",
                teacherId = insertedTeachers[3].id // Sneha Desai
            ),
            Batch(
                name = "Mathematics Advanced",
                time = "06:00 PM - 08:00 PM",
                teacherId = insertedTeachers[0].id // Rajesh Kumar
            )
        )

        batches.forEach { dao.insertBatch(it) }

        // Get inserted batches with IDs
        val insertedBatches = dao.getAllBatches()

        // 3. Seed Students
        val students = listOf(
            // Mathematics 10th Grade students
            Student(
                rollNumber = "P4100",
                name = "Aarav Mehta",
                contactNumber = "9876543220",
                totalFees = 15000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[0].id,
                paymentMode = "Installments",
                installmentType = "Monthly",
                referredBy = "Mukesh Mehta",
                board = "State Board",
                schoolId = null
            ),
            Student(
                rollNumber = "P4101",
                name = "Diya Singh",
                contactNumber = "9876543221",
                totalFees = 15000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[0].id,
                paymentMode = "One-time",
                installmentType = null,
                referredBy = null,
                board = "CBSE",
                schoolId = null
            ),
            Student(
                rollNumber = "P4102",
                name = "Kabir Joshi",
                contactNumber = "9876543222",
                totalFees = 15000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[0].id,
                paymentMode = "Installments",
                installmentType = "Quarterly",
                referredBy = "Diya Singh",
                board = "ICSE",
                schoolId = null
            ),
            // Physics 12th Grade students
            Student(
                rollNumber = "P4103",
                name = "Ananya Reddy",
                contactNumber = "9876543223",
                totalFees = 18000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[1].id,
                paymentMode = "Installments",
                installmentType = "Monthly",
                referredBy = null,
                board = "State Board",
                schoolId = null
            ),
            Student(
                rollNumber = "P4104",
                name = "Rohan Verma",
                contactNumber = "9876543224",
                totalFees = 18000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[1].id,
                paymentMode = "Installments",
                installmentType = "Half-yearly",
                referredBy = "Ananya Reddy",
                board = "CBSE",
                schoolId = null
            ),
            // Chemistry 11th Grade students
            Student(
                rollNumber = "P4105",
                name = "Ishaan Kapoor",
                contactNumber = "9876543225",
                totalFees = 16000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[2].id,
                paymentMode = "One-time",
                installmentType = null,
                referredBy = null,
                board = "ICSE",
                schoolId = null
            ),
            Student(
                rollNumber = "P4106",
                name = "Myra Shah",
                contactNumber = "9876543226",
                totalFees = 16000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[2].id,
                paymentMode = "Installments",
                installmentType = "Quarterly",
                referredBy = "Ishaan Kapoor",
                board = "State Board",
                schoolId = null
            ),
            // English Foundation students
            Student(
                rollNumber = "P4107",
                name = "Advait Gupta",
                contactNumber = "9876543227",
                totalFees = 12000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[3].id,
                paymentMode = "Installments",
                installmentType = "Monthly",
                referredBy = null,
                board = "State Board",
                schoolId = null
            ),
            Student(
                rollNumber = "P4108",
                name = "Saanvi Iyer",
                contactNumber = "9876543228",
                totalFees = 12000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[3].id,
                paymentMode = "One-time",
                installmentType = null,
                referredBy = null,
                board = "CBSE",
                schoolId = null
            ),
            // Mathematics Advanced students
            Student(
                rollNumber = "P4109",
                name = "Vihaan Agarwal",
                contactNumber = "9876543229",
                totalFees = 20000.0,
                // paidFees removed - calculated from fee_records
                batchId = insertedBatches[4].id,
                paymentMode = "Installments",
                installmentType = "Half-yearly",
                referredBy = "Aarav Mehta",
                board = "ICSE",
                schoolId = null
            )
        )

        students.forEach { dao.insertStudent(it) }

        // Get inserted students with IDs
        val insertedStudents = dao.getAllStudents()

        // 4. Seed Fee Records (for students who have paid)
        val feeRecords = mutableListOf<FeeRecord>()

        // Aarav Mehta - paid 10000 (2 payments)
        feeRecords.add(FeeRecord(
            studentId = insertedStudents[0].id,
            amountPaid = 5000.0,
            paymentMethod = "Cash",
            date = System.currentTimeMillis() - (60L * 24 * 60 * 60 * 1000),
            receiptId = "RCP-1001",
            remarks = "First installment"
        ))
        feeRecords.add(FeeRecord(
            studentId = insertedStudents[0].id,
            amountPaid = 5000.0,
            paymentMethod = "UPI",
            date = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000),
            receiptId = "RCP-1002",
            remarks = "Second installment"
        ))

        // Diya Singh - paid 15000 (full payment)
        feeRecords.add(FeeRecord(
            studentId = insertedStudents[1].id,
            amountPaid = 15000.0,
            paymentMethod = "Cheque",
            date = System.currentTimeMillis() - (75L * 24 * 60 * 60 * 1000),
            receiptId = "RCP-1003",
            remarks = "Full fee payment"
        ))

        // Kabir Joshi - paid 5000 (first installment)
        feeRecords.add(FeeRecord(
            studentId = insertedStudents[2].id,
            amountPaid = 5000.0,
            paymentMethod = "UPI",
            date = System.currentTimeMillis() - (45L * 24 * 60 * 60 * 1000),
            receiptId = "RCP-1004",
            remarks = "Quarterly installment"
        ))

        // Ananya Reddy - paid 12000 (3 payments)
        feeRecords.add(FeeRecord(
            studentId = insertedStudents[3].id,
            amountPaid = 6000.0,
            paymentMethod = "Cash",
            date = System.currentTimeMillis() - (60L * 24 * 60 * 60 * 1000),
            receiptId = "RCP-1005",
            remarks = "Initial payment"
        ))
        feeRecords.add(FeeRecord(
            studentId = insertedStudents[3].id,
            amountPaid = 3000.0,
            paymentMethod = "Cash",
            date = System.currentTimeMillis() - (40L * 24 * 60 * 60 * 1000),
            receiptId = "RCP-1006",
            remarks = "Monthly installment"
        ))
        feeRecords.add(FeeRecord(
            studentId = insertedStudents[3].id,
            amountPaid = 3000.0,
            paymentMethod = "UPI",
            date = System.currentTimeMillis() - (10L * 24 * 60 * 60 * 1000),
            receiptId = "RCP-1007",
            remarks = "Monthly installment"
        ))

        feeRecords.forEach { dao.insertFeeRecord(it) }

        // 5. Seed Attendance Records (last 10 days for first batch students)
        val attendanceRecords = mutableListOf<Attendance>()
        val mathBatchStudents = insertedStudents.filter { it.batchId == insertedBatches[0].id }

        for (daysAgo in 10 downTo 1) {
            val date = System.currentTimeMillis() - (daysAgo * 24 * 60 * 60 * 1000)
            mathBatchStudents.forEach { student ->
                attendanceRecords.add(Attendance(
                    studentId = student.id,
                    date = date,
                    isPresent = (daysAgo % 5 != 0) // Mark absent every 5th day for variety
                ))
            }
        }

        attendanceRecords.forEach { dao.insertAttendance(it) }
    }

    suspend fun clearAllData(context: Context) = withContext(Dispatchers.IO) {
        val db = AppDatabase.getDatabase(context)
        db.clearAllTables()
    }
}
