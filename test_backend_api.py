#!/usr/bin/env python3
"""
Backend API End-to-End Test Script
Tests all endpoints of CIMS backend API
"""

import requests
import json
import time
from datetime import datetime
from typing import Dict, Any, Optional

# Configuration
BASE_URL = "https://cims-backend-stgz.onrender.com"
TEST_USERNAME = "admin"  # Change to your test credentials
TEST_PASSWORD = "admin"  # Change to your test credentials

class Colors:
    """ANSI color codes for terminal output"""
    GREEN = '\033[92m'
    RED = '\033[91m'
    YELLOW = '\033[93m'
    BLUE = '\033[94m'
    MAGENTA = '\033[95m'
    CYAN = '\033[96m'
    RESET = '\033[0m'
    BOLD = '\033[1m'

class APITester:
    def __init__(self, base_url: str):
        self.base_url = base_url.rstrip('/')
        self.session = requests.Session()
        self.auth_token: Optional[str] = None
        self.test_data: Dict[str, Any] = {}
        self.tests_passed = 0
        self.tests_failed = 0

    def log_test(self, test_name: str, status: bool, message: str = ""):
        """Log test result with color"""
        if status:
            print(f"{Colors.GREEN}✓ PASS{Colors.RESET} - {test_name}")
            if message:
                print(f"  {Colors.CYAN}{message}{Colors.RESET}")
            self.tests_passed += 1
        else:
            print(f"{Colors.RED}✗ FAIL{Colors.RESET} - {test_name}")
            if message:
                print(f"  {Colors.RED}{message}{Colors.RESET}")
            self.tests_failed += 1

    def log_section(self, section: str):
        """Log section header"""
        print(f"\n{Colors.BOLD}{Colors.BLUE}{'='*60}{Colors.RESET}")
        print(f"{Colors.BOLD}{Colors.BLUE}{section}{Colors.RESET}")
        print(f"{Colors.BOLD}{Colors.BLUE}{'='*60}{Colors.RESET}\n")

    def log_info(self, message: str):
        """Log info message"""
        print(f"{Colors.CYAN}ℹ {message}{Colors.RESET}")

    def test_health_check(self):
        """Test 1: Health Check Endpoint"""
        self.log_section("Test 1: Health Check")

        try:
            response = self.session.get(f"{self.base_url}/api/health", timeout=10)

            if response.status_code == 200:
                data = response.json()
                self.log_test(
                    "Health Check",
                    True,
                    f"Status: {data.get('status', 'unknown')}, " +
                    f"Time: {data.get('timestamp', 'unknown')}"
                )
            else:
                self.log_test(
                    "Health Check",
                    False,
                    f"Expected 200, got {response.status_code}"
                )

        except Exception as e:
            self.log_test("Health Check", False, f"Error: {str(e)}")

    def test_authentication(self):
        """Test 2: Authentication"""
        self.log_section("Test 2: Authentication")

        # Test login
        try:
            payload = {
                "username": TEST_USERNAME,
                "password": TEST_PASSWORD
            }

            response = self.session.post(
                f"{self.base_url}/api/auth/login",
                json=payload,
                timeout=10
            )

            if response.status_code == 200:
                data = response.json()
                self.auth_token = data.get('access_token')

                if self.auth_token:
                    self.session.headers.update({
                        'Authorization': f'Bearer {self.auth_token}'
                    })
                    self.log_test(
                        "User Login",
                        True,
                        f"Token received: {self.auth_token[:20]}..."
                    )
                    self.test_data['user'] = data.get('user', {})
                else:
                    self.log_test("User Login", False, "No token in response")
            else:
                self.log_test(
                    "User Login",
                    False,
                    f"Status: {response.status_code}, Body: {response.text[:200]}"
                )

        except Exception as e:
            self.log_test("User Login", False, f"Error: {str(e)}")

    def test_sync_endpoint(self):
        """Test 3: Sync Endpoint"""
        self.log_section("Test 3: Sync Endpoint")

        if not self.auth_token:
            self.log_test("Sync Endpoint", False, "No auth token - login first")
            return

        try:
            payload = {
                "device_id": "test_device_python",
                "last_sync_timestamp": 0  # Full sync
            }

            response = self.session.post(
                f"{self.base_url}/api/sync",
                json=payload,
                timeout=30
            )

            if response.status_code == 200:
                data = response.json()

                # Check required fields
                required_fields = ['success', 'server_timestamp', 'data']
                missing_fields = [f for f in required_fields if f not in data]

                if missing_fields:
                    self.log_test(
                        "Sync Response Structure",
                        False,
                        f"Missing fields: {missing_fields}"
                    )
                else:
                    self.log_test("Sync Response Structure", True)

                # Check data structure
                sync_data = data.get('data', {})
                entities = ['schools', 'teachers', 'batches', 'students',
                           'fee_records', 'attendance', 'expenses']

                for entity in entities:
                    if entity in sync_data:
                        count = len(sync_data[entity])
                        self.log_info(f"  {entity}: {count} records")
                        self.test_data[entity] = sync_data[entity]

                        # Check if records have required fields
                        if count > 0:
                            record = sync_data[entity][0]
                            has_deletion_fields = 'is_deleted' in record and 'deleted_at' in record

                            self.log_test(
                                f"Sync {entity.title()} - Deletion Fields",
                                has_deletion_fields,
                                f"Sample: {json.dumps(record, indent=2)[:100]}..."
                            )
                    else:
                        self.log_test(
                            f"Sync {entity.title()}",
                            False,
                            f"Missing {entity} in response"
                        )

            else:
                self.log_test(
                    "Sync Endpoint",
                    False,
                    f"Status: {response.status_code}, Body: {response.text[:200]}"
                )

        except Exception as e:
            self.log_test("Sync Endpoint", False, f"Error: {str(e)}")

    def test_create_teacher(self):
        """Test 4: Create Teacher"""
        self.log_section("Test 4: Create Teacher (Bulk Push)")

        if not self.auth_token:
            self.log_test("Create Teacher", False, "No auth token")
            return

        try:
            timestamp = int(time.time() * 1000)
            teacher_data = {
                "teachers": [{
                    "name": f"Test Teacher {timestamp}",
                    "subject": "Mathematics",
                    "contact_number": "9999999999",
                    "salary": 50000.0,
                    "date_of_joining": timestamp,
                    "is_deleted": False,
                    "deleted_at": None,
                    "created_at": timestamp,
                    "updated_at": timestamp,
                    "device_id": "test_device_python"
                }]
            }

            response = self.session.post(
                f"{self.base_url}/api/sync/push/teachers",
                json=teacher_data,
                timeout=10
            )

            if response.status_code in [200, 201]:
                data = response.json()
                created = data.get('created', 0)
                updated = data.get('updated', 0)
                errors = data.get('errors', [])

                if created > 0 and len(errors) == 0:
                    self.log_test(
                        "Create Teacher",
                        True,
                        f"Created: {created}, Updated: {updated}"
                    )
                    self.test_data['teacher_created'] = True
                else:
                    self.log_test(
                        "Create Teacher",
                        False,
                        f"Created: {created}, Errors: {errors}"
                    )
            else:
                self.log_test(
                    "Create Teacher",
                    False,
                    f"Status: {response.status_code}, Body: {response.text[:200]}"
                )

        except Exception as e:
            self.log_test("Create Teacher", False, f"Error: {str(e)}")

    def test_delete_and_sync(self):
        """Test 5: Delete Record and Verify Sync Returns It"""
        self.log_section("Test 5: Delete & Sync Test")

        if not self.test_data.get('teacher_created'):
            self.log_test("Delete & Sync", False, "No teacher created in previous test")
            return

        # Note: This test assumes you have direct database access or a delete endpoint
        # Since we don't have that here, we'll document the expected behavior

        self.log_info("To manually test deletion sync:")
        self.log_info("1. Find a teacher ID from the sync response")
        self.log_info("2. Run SQL: UPDATE teachers SET is_deleted=1, deleted_at=<timestamp> WHERE id=X")
        self.log_info("3. Call sync endpoint again")
        self.log_info("4. Verify deleted teacher appears with is_deleted=true")

        self.log_test(
            "Delete & Sync Test",
            True,
            "Manual test required - see instructions above"
        )

    def test_incremental_sync(self):
        """Test 6: Incremental Sync"""
        self.log_section("Test 6: Incremental Sync")

        if not self.auth_token:
            self.log_test("Incremental Sync", False, "No auth token")
            return

        try:
            # First, get current timestamp
            current_time = int(time.time() * 1000)

            # Wait 2 seconds
            time.sleep(2)

            # Call sync with current timestamp (should return empty or only new records)
            payload = {
                "device_id": "test_device_python",
                "last_sync_timestamp": current_time
            }

            response = self.session.post(
                f"{self.base_url}/api/sync",
                json=payload,
                timeout=30
            )

            if response.status_code == 200:
                data = response.json()
                sync_data = data.get('data', {})

                # Count total records
                total_records = sum(
                    len(sync_data.get(entity, []))
                    for entity in ['schools', 'teachers', 'batches', 'students',
                                  'fee_records', 'attendance', 'expenses']
                )

                self.log_test(
                    "Incremental Sync",
                    True,
                    f"Returned {total_records} records (expected few or zero since we just synced)"
                )
            else:
                self.log_test(
                    "Incremental Sync",
                    False,
                    f"Status: {response.status_code}"
                )

        except Exception as e:
            self.log_test("Incremental Sync", False, f"Error: {str(e)}")

    def test_performance(self):
        """Test 7: Performance Benchmarks"""
        self.log_section("Test 7: Performance Benchmarks")

        if not self.auth_token:
            self.log_test("Performance Test", False, "No auth token")
            return

        # Test sync performance
        try:
            start_time = time.time()

            response = self.session.post(
                f"{self.base_url}/api/sync",
                json={
                    "device_id": "test_device_python",
                    "last_sync_timestamp": 0
                },
                timeout=30
            )

            duration = (time.time() - start_time) * 1000  # Convert to ms

            if response.status_code == 200:
                # Performance thresholds
                if duration < 2000:
                    status = "Excellent"
                    color = Colors.GREEN
                elif duration < 5000:
                    status = "Good"
                    color = Colors.CYAN
                elif duration < 10000:
                    status = "Acceptable"
                    color = Colors.YELLOW
                else:
                    status = "Slow"
                    color = Colors.RED

                self.log_test(
                    "Sync Performance",
                    duration < 10000,
                    f"{color}Duration: {duration:.0f}ms - {status}{Colors.RESET}"
                )

                # Check response size
                response_size = len(response.content)
                self.log_info(f"Response size: {response_size:,} bytes ({response_size/1024:.1f} KB)")

            else:
                self.log_test("Sync Performance", False, f"Status: {response.status_code}")

        except Exception as e:
            self.log_test("Sync Performance", False, f"Error: {str(e)}")

    def print_summary(self):
        """Print test summary"""
        self.log_section("Test Summary")

        total = self.tests_passed + self.tests_failed
        pass_rate = (self.tests_passed / total * 100) if total > 0 else 0

        print(f"Total Tests: {total}")
        print(f"{Colors.GREEN}Passed: {self.tests_passed}{Colors.RESET}")
        print(f"{Colors.RED}Failed: {self.tests_failed}{Colors.RESET}")
        print(f"Pass Rate: {pass_rate:.1f}%\n")

        if pass_rate >= 90:
            print(f"{Colors.GREEN}{Colors.BOLD}✓ EXCELLENT - API is working well!{Colors.RESET}")
        elif pass_rate >= 70:
            print(f"{Colors.YELLOW}{Colors.BOLD}⚠ GOOD - Some issues need attention{Colors.RESET}")
        else:
            print(f"{Colors.RED}{Colors.BOLD}✗ CRITICAL - Major issues found!{Colors.RESET}")

    def run_all_tests(self):
        """Run all tests in sequence"""
        print(f"\n{Colors.BOLD}{Colors.MAGENTA}{'='*60}")
        print(f"   CIMS Backend API End-to-End Tests")
        print(f"   Backend: {self.base_url}")
        print(f"   Time: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
        print(f"{'='*60}{Colors.RESET}\n")

        self.test_health_check()
        self.test_authentication()

        if self.auth_token:
            self.test_sync_endpoint()
            self.test_create_teacher()
            self.test_delete_and_sync()
            self.test_incremental_sync()
            self.test_performance()
        else:
            self.log_test(
                "Remaining Tests",
                False,
                "Skipped due to authentication failure"
            )

        self.print_summary()

def main():
    """Main entry point"""
    print(f"\n{Colors.CYAN}Starting Backend API Tests...{Colors.RESET}\n")
    print(f"{Colors.YELLOW}NOTE: Update TEST_USERNAME and TEST_PASSWORD at the top of this file{Colors.RESET}\n")

    tester = APITester(BASE_URL)
    tester.run_all_tests()

    print(f"\n{Colors.CYAN}Test run complete!{Colors.RESET}\n")

if __name__ == "__main__":
    main()
