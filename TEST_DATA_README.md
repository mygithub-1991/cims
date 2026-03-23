# Test Data Information

## Overview
This project includes pre-seeded test data for testing purposes. The test data is automatically loaded when you first open the app.

## Test Data Included

### Teachers (4)
1. **Rajesh Kumar** - Mathematics (₹35,000/month)
2. **Priya Sharma** - Physics (₹32,000/month)
3. **Amit Patel** - Chemistry (₹33,000/month)
4. **Sneha Desai** - English (₹28,000/month)

### Batches (5)
1. Mathematics 10th Grade (08:00 AM - 10:00 AM) - Rajesh Kumar
2. Physics 12th Grade (10:30 AM - 12:30 PM) - Priya Sharma
3. Chemistry 11th Grade (02:00 PM - 04:00 PM) - Amit Patel
4. English Foundation (05:00 PM - 06:30 PM) - Sneha Desai
5. Mathematics Advanced (06:00 PM - 08:00 PM) - Rajesh Kumar

### Students (10)
Roll numbers: **P4100 to P4109**

Students are distributed across different batches with varying fee statuses:
- Some with full payment completed
- Some with partial payments (installments)
- Different payment modes (Cash, UPI, Cheque)
- Various installment types (Monthly, Quarterly, Half-yearly)

### Fee Records (7)
Multiple fee payment transactions for students who have made payments.

### Attendance Records
Last 10 days of attendance for Mathematics 10th Grade batch students.

## How to Use

### Testing the App
The test data is automatically seeded when you launch the app for the first time. You can:
- View all students, teachers, and batches
- Test fee collection with students who have pending balances
- Mark attendance for students
- View reports
- Test soft delete and recovery features

### Clearing Test Data
If you need to clear all data and start fresh, you can use the database clear function in the app.

## Before Production Release

**IMPORTANT:** Before releasing to production, you must:

1. Remove the test data seeding code from `DashboardActivity.kt`:
   ```kotlin
   // Remove these lines:
   lifecycleScope.launch {
       TestDataSeeder.seedDatabase(this@DashboardActivity)
   }
   ```

2. Delete the following files:
   - `app/src/main/java/com/p4mindset/tutorials/TestDataSeeder.kt`
   - `TEST_DATA_README.md` (this file)

3. Consider clearing the database on test devices before distribution.

## Test Credentials
- **Username:** admin
- **Password:** admin

## Notes
- All phone numbers are dummy: 9876543210-9876543229
- All dates are relative to the current date
- Fee amounts range from ₹12,000 to ₹20,000
- Receipt IDs start from RCP-1001
