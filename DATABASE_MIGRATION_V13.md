# Database Migration v12 → v13: Remove paidFees Column

## Changes Made

### 1. Student Entity (`Student.kt`)
- **Removed**: `paidFees: Double` field
- **Reason**: Denormalized data causes inconsistencies when fee records are deleted/voided

### 2. New Helper Class (`StudentWithFees.kt`)
- Created data class to combine Student with calculated paidFees
- Includes helper properties: `remainingFees`, `isFullyPaid`, `paymentPercentage`

### 3. AppDao (`AppDao.kt`)
- **Added**: `getStudentPaidFees(studentId: Int): Double`
- Calculates sum of `amountPaid` from `fee_records` where `isDeleted = 0`

### 4. Database Migration (`AppDatabase.kt`)
- **Version**: 12 → 13
- **Migration**: `MIGRATION_12_13`
- **Action**: Recreates students table without `paidFees` column

## Files That Need Updates

### Critical (Breaks compilation):
1. ✅ `Student.kt` - Removed field
2. ✅ `AppDatabase.kt` - Added migration
3. ✅ `AppDao.kt` - Added calculation method
4. ✅ `StudentWithFees.kt` - Created helper class
5. ⏳ `FeeViewModel.kt` - Remove update to `paidFees` (lines 147-149)
6. ⏳ `FeeListViewModel.kt` - Remove update to `paidFees` (lines 194-196)
7. ⏳ `StudentRepository.kt` - May reference paidFees
8. ⏳ `AddStudentViewModel.kt` - May set initial paidFees
9. ⏳ `ApiModels.kt` - StudentApi still has paidFees (for sync)
10. ⏳ `TestDataSeeder.kt` - Sets paidFees when creating test data
11. ⏳ `StudentListActivity.kt` - Displays paidFees
12. ⏳ `FeeActivity.kt` - Displays paidFees
13. ⏳ `ReportsViewModel.kt` - Calculations use paidFees

### Backend (Separate task):
1. `models.py` - Add computed property
2. `schemas.py` - Update response schema
3. `students.py` - Remove paidFees updates
4. `fee_records.py` - Remove paidFees updates
5. Create Alembic migration to drop column

## Migration Strategy

### Phase 1: App-Only (Current)
- Android app calculates paidFees locally
- Backend still has column (for compatibility)
- Sync will fail if backend sends paidFees

### Phase 2: Backend Update
- Add computed property in backend
- Create migration to drop column
- Update API responses

### Phase 3: Full Deployment
- Deploy backend first
- Update all Android clients
- Verify sync works correctly

## Testing Checklist

- [ ] Build compiles successfully
- [ ] Migration runs without errors
- [ ] Student list shows correct paid/remaining fees
- [ ] Fee collection works correctly
- [ ] Fee void/delete updates calculations
- [ ] Reports show correct totals
- [ ] Sync works with backend (after backend update)
