# Backend Sync API Specification

## Overview

This document specifies the backend changes required to support the mobile app's two-way sync system.

---

## 1. API Endpoint: `/api/sync` (GET/POST)

### **Purpose**
Incremental sync endpoint that returns all records modified (created/updated/deleted) since the client's last sync.

### **Request**

```json
POST /api/sync
Content-Type: application/json
Authorization: Bearer {token}

{
  "device_id": "android_unique_device_id",
  "last_sync_timestamp": 1234567890  // Unix timestamp in milliseconds, 0 for full sync
}
```

### **Response**

```json
{
  "success": true,
  "message": "Sync completed",
  "server_timestamp": 1234567999,  // Server's current timestamp
  "data": {
    "schools": [
      {
        "id": 1,
        "school_name": "ABC School",
        "address": "123 Main St",
        "pincode": "123456",
        "is_deleted": false,
        "deleted_at": null,
        "created_at": 1234567000,
        "updated_at": 1234567500,
        "device_id": "web_dashboard"
      },
      {
        "id": 5,
        "school_name": "XYZ School",
        "address": "456 Oak Ave",
        "pincode": "654321",
        "is_deleted": true,  // DELETED RECORD
        "deleted_at": 1234567800,
        "created_at": 1234567000,
        "updated_at": 1234567800,
        "device_id": "web_dashboard"
      }
    ],
    "teachers": [...],
    "batches": [...],
    "students": [...],
    "fee_records": [...],
    "attendance": [...],
    "expenses": [...]
  }
}
```

### **Key Requirements**

1. **Include Deleted Records**: Return records where `deleted_at >= last_sync_timestamp`
2. **Filter by Timestamp**: Return records where `updated_at >= last_sync_timestamp OR deleted_at >= last_sync_timestamp`
3. **Soft Deletes Only**: Never hard delete records; always use `is_deleted=true` and `deleted_at`
4. **Server Timestamp**: Return server's current timestamp so mobile knows when this sync happened

---

## 2. Implementation Examples

### **Python (FastAPI)**

```python
from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session
from typing import List
import time

router = APIRouter()

class SyncRequest(BaseModel):
    device_id: str
    last_sync_timestamp: int

class SyncResponse(BaseModel):
    success: bool
    message: str
    server_timestamp: int
    data: SyncData

class SyncData(BaseModel):
    schools: List[SchoolSchema]
    teachers: List[TeacherSchema]
    batches: List[BatchSchema]
    students: List[StudentSchema]
    fee_records: List[FeeRecordSchema]
    attendance: List[AttendanceSchema]
    expenses: List[ExpenseSchema]

@router.post("/sync", response_model=SyncResponse)
async def sync_data(
    request: SyncRequest,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    """
    Incremental sync endpoint
    Returns all records modified since last_sync_timestamp
    """
    last_sync = request.last_sync_timestamp
    
    # Get current server timestamp (milliseconds)
    server_timestamp = int(time.time() * 1000)
    
    # Fetch all modified records (including deleted)
    # CRITICAL: Use OR condition for updated_at and deleted_at
    
    # Schools
    schools = db.query(School).filter(
        (School.updated_at >= last_sync) | 
        (School.deleted_at >= last_sync)
    ).all()
    
    # Teachers
    teachers = db.query(Teacher).filter(
        (Teacher.updated_at >= last_sync) | 
        (Teacher.deleted_at >= last_sync)
    ).all()
    
    # Batches
    batches = db.query(Batch).filter(
        (Batch.updated_at >= last_sync) | 
        (Batch.deleted_at >= last_sync)
    ).all()
    
    # Students
    students = db.query(Student).filter(
        (Student.updated_at >= last_sync) | 
        (Student.deleted_at >= last_sync)
    ).all()
    
    # Fee Records
    fee_records = db.query(FeeRecord).filter(
        (FeeRecord.created_at >= last_sync) |  # Fee records are immutable
        (FeeRecord.deleted_at >= last_sync)
    ).all()
    
    # Attendance (last 30 days only to limit data)
    thirty_days_ago = server_timestamp - (30 * 24 * 60 * 60 * 1000)
    attendance = db.query(Attendance).filter(
        Attendance.created_at >= max(last_sync, thirty_days_ago)
    ).all()
    
    # Expenses
    expenses = db.query(Expense).filter(
        (Expense.updated_at >= last_sync) | 
        (Expense.deleted_at >= last_sync)
    ).all()
    
    return SyncResponse(
        success=True,
        message="Sync completed successfully",
        server_timestamp=server_timestamp,
        data=SyncData(
            schools=schools,
            teachers=teachers,
            batches=batches,
            students=students,
            fee_records=fee_records,
            attendance=attendance,
            expenses=expenses
        )
    )
```

### **Database Models Requirements**

All entities must have these columns:

```python
from sqlalchemy import Column, Integer, String, Boolean, BigInteger

class BaseModel:
    id = Column(Integer, primary_key=True, index=True)
    is_deleted = Column(Boolean, default=False, nullable=False)
    deleted_at = Column(BigInteger, nullable=True)  # Unix timestamp in ms
    created_at = Column(BigInteger, nullable=False)  # Unix timestamp in ms
    updated_at = Column(BigInteger, nullable=False)  # Unix timestamp in ms
    device_id = Column(String, nullable=True)  # Track which device created/modified
```

### **Auto-Update Timestamps**

```python
from sqlalchemy import event
import time

def update_timestamps(mapper, connection, target):
    """Auto-update updated_at on every update"""
    target.updated_at = int(time.time() * 1000)

# Register event listener for all models
for model in [Student, Teacher, Batch, Expense, FeeRecord]:
    event.listen(model, 'before_update', update_timestamps)
```

---

## 3. Bulk Push Endpoints

### **Purpose**
Accept bulk data from mobile app and create/update records using upsert logic.

### **Endpoints**

```
POST /api/sync/push/schools     - Bulk create/update schools
POST /api/sync/push/teachers    - Bulk create/update teachers
POST /api/sync/push/batches     - Bulk create/update batches
POST /api/sync/push/students    - Bulk create/update students
POST /api/sync/push/fee_records - Bulk create/update fee records
POST /api/sync/push/attendance  - Bulk create/update attendance
POST /api/sync/push/expenses    - Bulk create/update expenses
```

### **Request Example**

```json
POST /api/sync/push/teachers
Content-Type: application/json
Authorization: Bearer {token}

{
  "teachers": [
    {
      "id": 1,  // Server ID if known, null if new
      "name": "John Doe",
      "subject": "Mathematics",
      "contact_number": "1234567890",
      "salary": 50000.0,
      "date_of_joining": 1234567000,
      "is_deleted": false,
      "deleted_at": null,
      "created_at": 1234567000,
      "updated_at": 1234567500,
      "device_id": "android_abc123"
    }
  ]
}
```

### **Response**

```json
{
  "success": true,
  "created": 5,
  "updated": 3,
  "errors": []
}
```

### **Implementation (Upsert Logic)**

```python
@router.post("/sync/push/teachers")
async def push_teachers(
    request: BulkTeachersRequest,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    """
    Bulk create or update teachers using upsert logic
    """
    created = 0
    updated = 0
    errors = []
    
    for teacher_data in request.teachers:
        try:
            # Try to find existing record by ID or unique fields
            existing = None
            
            if teacher_data.id:
                # Match by server ID (most reliable)
                existing = db.query(Teacher).filter_by(id=teacher_data.id).first()
            
            if not existing:
                # Fallback: match by unique fields
                existing = db.query(Teacher).filter_by(
                    name=teacher_data.name,
                    contact_number=teacher_data.contact_number
                ).first()
            
            if existing:
                # Update existing record
                for key, value in teacher_data.dict(exclude={'id'}).items():
                    setattr(existing, key, value)
                existing.updated_at = int(time.time() * 1000)
                updated += 1
            else:
                # Create new record
                new_teacher = Teacher(**teacher_data.dict(exclude={'id'}))
                new_teacher.created_at = int(time.time() * 1000)
                new_teacher.updated_at = new_teacher.created_at
                db.add(new_teacher)
                created += 1
                
        except Exception as e:
            errors.append({
                "teacher": teacher_data.name,
                "error": str(e)
            })
    
    db.commit()
    
    return {
        "success": len(errors) == 0,
        "created": created,
        "updated": updated,
        "errors": errors
    }
```

---

## 4. Soft Delete Implementation

### **Endpoint**

```
DELETE /api/teachers/{id}
```

### **Implementation**

```python
@router.delete("/teachers/{teacher_id}")
async def delete_teacher(
    teacher_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user)
):
    """
    Soft delete a teacher (never hard delete)
    """
    teacher = db.query(Teacher).filter_by(id=teacher_id).first()
    
    if not teacher:
        raise HTTPException(status_code=404, detail="Teacher not found")
    
    # Soft delete
    teacher.is_deleted = True
    teacher.deleted_at = int(time.time() * 1000)
    teacher.updated_at = teacher.deleted_at
    
    db.commit()
    
    return {"success": True, "message": "Teacher deleted"}
```

### **CRITICAL: Never Hard Delete**

```python
# ❌ NEVER DO THIS
db.delete(teacher)

# ✅ ALWAYS DO THIS
teacher.is_deleted = True
teacher.deleted_at = int(time.time() * 1000)
```

---

## 5. Database Migration

### **Add Required Columns**

```sql
-- Add to all tables

-- Schools
ALTER TABLE schools ADD COLUMN is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE schools ADD COLUMN deleted_at BIGINT DEFAULT NULL;
ALTER TABLE schools ADD COLUMN device_id VARCHAR(255) DEFAULT NULL;

-- Teachers
ALTER TABLE teachers ADD COLUMN is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE teachers ADD COLUMN deleted_at BIGINT DEFAULT NULL;
ALTER TABLE teachers ADD COLUMN device_id VARCHAR(255) DEFAULT NULL;

-- Batches
ALTER TABLE batches ADD COLUMN is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE batches ADD COLUMN deleted_at BIGINT DEFAULT NULL;
ALTER TABLE batches ADD COLUMN device_id VARCHAR(255) DEFAULT NULL;

-- Students
ALTER TABLE students ADD COLUMN is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE students ADD COLUMN deleted_at BIGINT DEFAULT NULL;
ALTER TABLE students ADD COLUMN device_id VARCHAR(255) DEFAULT NULL;

-- Fee Records
ALTER TABLE fee_records ADD COLUMN is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE fee_records ADD COLUMN deleted_at BIGINT DEFAULT NULL;
ALTER TABLE fee_records ADD COLUMN device_id VARCHAR(255) DEFAULT NULL;

-- Expenses
ALTER TABLE expenses ADD COLUMN is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE expenses ADD COLUMN deleted_at BIGINT DEFAULT NULL;
ALTER TABLE expenses ADD COLUMN device_id VARCHAR(255) DEFAULT NULL;

-- Attendance (usually doesn't need soft delete, but add for consistency)
ALTER TABLE attendance ADD COLUMN is_deleted BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE attendance ADD COLUMN deleted_at BIGINT DEFAULT NULL;
ALTER TABLE attendance ADD COLUMN device_id VARCHAR(255) DEFAULT NULL;

-- Add indexes for sync queries (IMPORTANT for performance)
CREATE INDEX idx_teachers_updated_at ON teachers(updated_at);
CREATE INDEX idx_teachers_deleted_at ON teachers(deleted_at);
CREATE INDEX idx_batches_updated_at ON batches(updated_at);
CREATE INDEX idx_batches_deleted_at ON batches(deleted_at);
CREATE INDEX idx_students_updated_at ON students(updated_at);
CREATE INDEX idx_students_deleted_at ON students(deleted_at);
CREATE INDEX idx_expenses_updated_at ON expenses(updated_at);
CREATE INDEX idx_expenses_deleted_at ON expenses(deleted_at);
```

---

## 6. Testing the Backend

### **Test 1: Sync Endpoint Returns Deleted Records**

```bash
# Delete a teacher via SQL
UPDATE teachers SET is_deleted=true, deleted_at=1234567890 WHERE id=5;

# Call sync endpoint
curl -X POST http://localhost:8000/api/sync \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "device_id": "test_device",
    "last_sync_timestamp": 0
  }'

# Verify response includes teacher with is_deleted=true
```

### **Test 2: Upsert Logic Works**

```bash
# Push same teacher twice
curl -X POST http://localhost:8000/api/sync/push/teachers \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "teachers": [{
      "name": "John Doe",
      "contact_number": "1234567890",
      "subject": "Math",
      "salary": 50000
    }]
  }'

# Second push should update, not create duplicate
# Verify: created=1, updated=0 on first push
# Verify: created=0, updated=1 on second push
```

### **Test 3: Incremental Sync**

```bash
# First sync (get everything)
SYNC1=$(curl -X POST http://localhost:8000/api/sync \
  -d '{"device_id": "test", "last_sync_timestamp": 0}')

# Extract server_timestamp from response
TIMESTAMP=$(echo $SYNC1 | jq -r '.server_timestamp')

# Update a teacher
UPDATE teachers SET salary=60000 WHERE id=1;

# Second sync (should only get updated teacher)
SYNC2=$(curl -X POST http://localhost:8000/api/sync \
  -d "{\"device_id\": \"test\", \"last_sync_timestamp\": $TIMESTAMP}")

# Verify: Only 1 teacher in response (the updated one)
```

---

## 7. Production Checklist

- [ ] All tables have `is_deleted`, `deleted_at`, `device_id` columns
- [ ] All tables have indexes on `updated_at` and `deleted_at`
- [ ] Sync endpoint filters by `updated_at >= lastSync OR deleted_at >= lastSync`
- [ ] Sync endpoint returns `server_timestamp`
- [ ] All delete operations use soft delete (is_deleted=true)
- [ ] Bulk push endpoints use upsert logic (create or update)
- [ ] Timestamps are in milliseconds (not seconds)
- [ ] All responses include `is_deleted` and `deleted_at` fields
- [ ] Test: Delete via SQL → Appears in sync response
- [ ] Test: Update on server → Appears in incremental sync
- [ ] Test: Push same record twice → Updates instead of duplicating

---

## 8. Performance Considerations

### **Pagination (Optional)**

For large datasets, consider pagination:

```python
@router.post("/sync")
async def sync_data(
    request: SyncRequest,
    page: int = 1,
    page_size: int = 1000,
    db: Session = Depends(get_db)
):
    offset = (page - 1) * page_size
    
    students = db.query(Student).filter(
        (Student.updated_at >= request.last_sync_timestamp) |
        (Student.deleted_at >= request.last_sync_timestamp)
    ).offset(offset).limit(page_size).all()
    
    # ... rest of sync logic
```

### **Compression**

For large sync payloads, use gzip compression:

```python
from fastapi.responses import Response
import gzip

response_data = json.dumps(sync_response)
compressed = gzip.compress(response_data.encode())

return Response(
    content=compressed,
    media_type="application/json",
    headers={"Content-Encoding": "gzip"}
)
```

---

## Summary

The backend must:
1. ✅ Return deleted records in sync response
2. ✅ Filter by `updated_at >= lastSync OR deleted_at >= lastSync`
3. ✅ Use soft deletes only (never hard delete)
4. ✅ Implement upsert logic on bulk push
5. ✅ Return server timestamp for tracking
6. ✅ Add indexes for performance

This ensures perfect two-way sync between server and mobile!
