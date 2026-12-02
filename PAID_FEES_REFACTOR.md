# Paid Fees Refactoring - Remove Denormalized Field

## Problem
The `paid_fees` field in the Student table is denormalized data that causes inconsistencies:
- When fee records are deleted/voided, `paid_fees` doesn't update automatically
- Requires manual synchronization between `fee_records` and `students` tables
- Source of potential data corruption

## Solution
Calculate `paid_fees` dynamically from `fee_records` table instead of storing it.

## Changes Required

### Android App

1. **Remove `paidFees` from Student entity**
   - Create migration v12 → v13
   - Drop `paidFees` column
   
2. **Add DAO method to calculate paid fees**
   ```kotlin
   @Query("SELECT COALESCE(SUM(amountPaid), 0.0) FROM fee_records WHERE studentId = :studentId AND isDeleted = 0")
   suspend fun getStudentPaidFees(studentId: Int): Double
   ```

3. **Create StudentWithFees data class**
   ```kotlin
   data class StudentWithFees(
       val student: Student,
       val paidFees: Double
   )
   ```

4. **Update all code using paidFees**
   - StudentListActivity
   - FeeActivity/FeeViewModel
   - ReportsActivity
   - PdfReceiptGenerator

### Backend API

1. **Remove `paid_fees` column from database**
   - Create Alembic migration
   - Drop column from students table

2. **Add computed property in Student model**
   ```python
   @property
   def paid_fees(self) -> float:
       return sum(
           record.amount_paid 
           for record in self.fee_records 
           if not record.is_deleted
       )
   ```

3. **Update StudentResponse schema**
   - Compute `paid_fees` from relationship

4. **Remove all code that updates `paid_fees`**
   - fee_records.py router
   - students.py router

## Migration Steps

### Step 1: Android App Migration
1. Create new database version
2. Drop paid_fees column
3. Update all queries

### Step 2: Backend Migration
1. Create Alembic migration to drop column
2. Update models and schemas
3. Test API responses

### Step 3: Sync Compatibility
- Old app versions will fail (incompatible schema)
- Force update required or handle gracefully

## Benefits
- Single source of truth (fee_records table)
- Automatic consistency
- No manual synchronization needed
- Correct calculations even after deletions/voids
