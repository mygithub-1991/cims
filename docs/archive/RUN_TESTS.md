# How to Run End-to-End Tests

## Prerequisites

### 1. Python Environment
```bash
# Install Python 3.7+ if not already installed
python --version

# Install required packages
pip install requests
```

### 2. Test Credentials
Edit `test_backend_api.py` and update:
```python
TEST_USERNAME = "your_username"  # Line 13
TEST_PASSWORD = "your_password"  # Line 14
```

### 3. Backend Status
Verify backend is running:
```bash
curl https://cims-backend-stgz.onrender.com/api/health
```

---

## Running Backend API Tests

### Quick Start
```bash
# Navigate to project directory
cd C:\Users\svishwa1\AndroidStudioProjects\P4MindsetTutorial

# Run tests
python test_backend_api.py
```

### Expected Output
```
════════════════════════════════════════════════════════════
   CIMS Backend API End-to-End Tests
   Backend: https://cims-backend-stgz.onrender.com
   Time: 2026-04-07 14:30:45
════════════════════════════════════════════════════════════

════════════════════════════════════════════════════════════
Test 1: Health Check
════════════════════════════════════════════════════════════

✓ PASS - Health Check
  Status: healthy, Time: 2026-04-07T14:30:45Z

════════════════════════════════════════════════════════════
Test 2: Authentication
════════════════════════════════════════════════════════════

✓ PASS - User Login
  Token received: eyJhbGciOiJIUzI1NiIsI...

... (more tests)

════════════════════════════════════════════════════════════
Test Summary
════════════════════════════════════════════════════════════

Total Tests: 12
Passed: 11
Failed: 1
Pass Rate: 91.7%

✓ EXCELLENT - API is working well!
```

---

## Tests Included

### Test 1: Health Check
- Verifies backend is responding
- Checks `/api/health` endpoint

### Test 2: Authentication
- Tests login with credentials
- Validates JWT token generation

### Test 3: Sync Endpoint
- Tests full sync (last_sync_timestamp=0)
- Validates all entity types returned
- Checks for required fields (is_deleted, deleted_at)

### Test 4: Create Teacher (Bulk Push)
- Tests bulk push endpoint
- Creates a test teacher record
- Validates upsert logic

### Test 5: Delete & Sync
- Documents manual testing procedure
- Verifies deleted records appear in sync

### Test 6: Incremental Sync
- Tests timestamp-based sync
- Validates only changed records returned

### Test 7: Performance Benchmarks
- Measures sync endpoint response time
- Checks response size
- Provides performance rating

---

## Android App Manual Testing

See `ANDROID_E2E_TEST_GUIDE.md` for detailed Android app testing procedures.

---

## Integration Testing

See `INTEGRATION_TEST_SCENARIOS.md` for end-to-end workflows testing app + backend together.

---

## Troubleshooting

### Issue: "Connection Error"
```
Solution:
- Check internet connection
- Verify backend URL is correct
- Try: curl https://cims-backend-stgz.onrender.com/api/health
```

### Issue: "Authentication Failed"
```
Solution:
- Verify TEST_USERNAME and TEST_PASSWORD are correct
- Try logging in via web interface first
- Check if account is active
```

### Issue: "Import Error: No module named 'requests'"
```
Solution:
pip install requests
```

### Issue: "Sync endpoint returns 500"
```
Solution:
- Check backend logs
- Verify database is accessible
- Ensure all migrations ran successfully
```

---

## Advanced Testing

### Test Specific Endpoint
```python
# In test_backend_api.py, comment out tests you don't want to run

def run_all_tests(self):
    # self.test_health_check()  # Comment to skip
    self.test_authentication()
    self.test_sync_endpoint()
    # ... etc
```

### Test with Custom Data
```python
# Edit test_create_teacher() method
teacher_data = {
    "teachers": [{
        "name": "Your Custom Name",
        "subject": "Your Subject",
        # ... rest of fields
    }]
}
```

### Test Performance Under Load
```bash
# Run multiple times
for i in {1..10}; do
    echo "Run $i:"
    python test_backend_api.py | grep "Sync Performance"
done
```

---

## Continuous Integration

### GitHub Actions Example
```yaml
name: Backend API Tests

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - name: Set up Python
        uses: actions/setup-python@v2
        with:
          python-version: '3.9'
      - name: Install dependencies
        run: pip install requests
      - name: Run API tests
        run: python test_backend_api.py
        env:
          TEST_USERNAME: ${{ secrets.TEST_USERNAME }}
          TEST_PASSWORD: ${{ secrets.TEST_PASSWORD }}
```

---

## Next Steps

After backend tests pass:
1. ✅ Run Android app tests (see `ANDROID_E2E_TEST_GUIDE.md`)
2. ✅ Run integration tests (see `INTEGRATION_TEST_SCENARIOS.md`)
3. ✅ Verify all critical scenarios from `SYNC_TEST_PLAN.md`
4. ✅ Deploy to production (see `PRODUCTION_DEPLOYMENT_GUIDE.md`)

---

## Support

If tests fail:
1. Check backend logs
2. Review `BACKEND_SYNC_SPECIFICATION.md` to ensure backend is properly implemented
3. Verify database schema has all required columns
4. Check network connectivity
5. Review error messages carefully

---

**Test Script Version**: 1.0  
**Last Updated**: 2026-04-07
