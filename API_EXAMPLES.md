# API Usage Examples

Backend API is running at: **http://localhost:8000**

## School Management

### 1. Add New Schools

Add a few sample schools to get started:

```bash
# Add School 1
curl -X POST http://localhost:8000/api/schools/ \
  -H "Content-Type: application/json" \
  -d '{
    "school_name": "Delhi Public School",
    "address": "Sector 45, Gurgaon, Haryana",
    "pincode": "122003"
  }'

# Add School 2
curl -X POST http://localhost:8000/api/schools/ \
  -H "Content-Type: application/json" \
  -d '{
    "school_name": "Kendriya Vidyalaya",
    "address": "Sector 8, R.K. Puram, New Delhi",
    "pincode": "110022"
  }'

# Add School 3
curl -X POST http://localhost:8000/api/schools/ \
  -H "Content-Type: application/json" \
  -d '{
    "school_name": "St. Xavier High School",
    "address": "Park Street, Kolkata",
    "pincode": "700016"
  }'

# Add School 4
curl -X POST http://localhost:8000/api/schools/ \
  -H "Content-Type: application/json" \
  -d '{
    "school_name": "DAV Public School",
    "address": "Sector 14, Faridabad, Haryana",
    "pincode": "121007"
  }'

# Add School 5
curl -X POST http://localhost:8000/api/schools/ \
  -H "Content-Type: application/json" \
  -d '{
    "school_name": "Ryan International School",
    "address": "Sohna Road, Gurgaon, Haryana",
    "pincode": "122018"
  }'
```

### 2. List All Schools

```bash
curl http://localhost:8000/api/schools/
```

### 3. Get Specific School

```bash
curl http://localhost:8000/api/schools/1
```

### 4. Update School

```bash
curl -X PUT http://localhost:8000/api/schools/1 \
  -H "Content-Type: application/json" \
  -d '{
    "school_name": "Delhi Public School (DPS)",
    "address": "Sector 45, Gurgaon, Haryana - Updated",
    "pincode": "122003"
  }'
```

### 5. Soft Delete School

```bash
curl -X DELETE "http://localhost:8000/api/schools/1?soft=true"
```

### 6. List Including Deleted Schools

```bash
curl "http://localhost:8000/api/schools/?include_deleted=true"
```

### 7. Restore Deleted School

```bash
curl -X POST http://localhost:8000/api/schools/1/restore
```

### 8. Hard Delete School (Permanent)

```bash
curl -X DELETE "http://localhost:8000/api/schools/1?soft=false"
```

## Using in Android App

After adding schools via API:

1. **Sync Data**: Open the Android app and pull to refresh or trigger sync
2. **Add Student**: 
   - Navigate to "Add Student" screen
   - Select school from dropdown
   - Select board (State Board, ICSE, CBSE, Others)
   - Complete student registration

3. **Edit Student**:
   - Open student details
   - Click Edit
   - Change school selection if needed
   - Save changes

## API Documentation

Visit: **http://localhost:8000/docs**

This opens the interactive Swagger UI where you can:
- View all available endpoints
- Test API calls directly from browser
- See request/response schemas
- Understand parameters and responses

## Quick Test Script (PowerShell)

Save as `add-schools.ps1`:

```powershell
$schools = @(
    @{school_name="Delhi Public School"; address="Sector 45, Gurgaon"; pincode="122003"},
    @{school_name="Kendriya Vidyalaya"; address="R.K. Puram, Delhi"; pincode="110022"},
    @{school_name="St. Xavier High School"; address="Park Street, Kolkata"; pincode="700016"},
    @{school_name="DAV Public School"; address="Sector 14, Faridabad"; pincode="121007"},
    @{school_name="Ryan International School"; address="Sohna Road, Gurgaon"; pincode="122018"}
)

foreach ($school in $schools) {
    $body = $school | ConvertTo-Json
    Invoke-RestMethod -Uri "http://localhost:8000/api/schools/" `
        -Method Post `
        -ContentType "application/json" `
        -Body $body
    Write-Host "Added: $($school.school_name)"
}
```

Run with: `.\add-schools.ps1`

## Quick Test Script (Bash)

Save as `add-schools.sh`:

```bash
#!/bin/bash

schools=(
    '{"school_name":"Delhi Public School","address":"Sector 45, Gurgaon","pincode":"122003"}'
    '{"school_name":"Kendriya Vidyalaya","address":"R.K. Puram, Delhi","pincode":"110022"}'
    '{"school_name":"St. Xavier High School","address":"Park Street, Kolkata","pincode":"700016"}'
    '{"school_name":"DAV Public School","address":"Sector 14, Faridabad","pincode":"121007"}'
    '{"school_name":"Ryan International School","address":"Sohna Road, Gurgaon","pincode":"122018"}'
)

for school in "${schools[@]}"; do
    curl -X POST http://localhost:8000/api/schools/ \
        -H "Content-Type: application/json" \
        -d "$school"
    echo ""
done
```

Run with: `bash add-schools.sh`
