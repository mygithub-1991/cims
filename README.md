# Coaching Institute Management System (CIMS)

## Overview
A modern Android application for managing coaching institute operations including students, teachers, batches, fees, attendance, and expenses.

## Architecture
- **Pattern**: MVVM (Model-View-ViewModel) with 100% coverage
- **DI**: Hilt (Google's recommended dependency injection)
- **Database**: Room with soft delete support
- **Backend**: RESTful API with offline-first strategy
- **UI**: Material Design with Navigation Drawer

## Key Features
- ✅ Student Management (CRUD + fees tracking)
- ✅ Teacher Management (CRUD with batch assignments)
- ✅ Batch Management (scheduling, capacity tracking)
- ✅ Fee Management (payment processing, PDF receipts)
- ✅ Expense Tracking (categories, reporting)
- ✅ Attendance System (batch-wise marking)
- ✅ Reports (financial, attendance, expense analytics)
- ✅ Soft Delete with Recovery (30-day retention)
- ✅ Two-Way Sync (API-first with offline support)
- ✅ Hard Delete Audit System (debugging tool)

## Technical Stack
- **Language**: Kotlin 1.9.20
- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 34 (Android 14)
- **Build Tool**: Gradle 8.13 with KSP

### Key Libraries
- Room 2.6.1 (Local database)
- Hilt 2.48 (Dependency injection)
- Retrofit 2.9.0 (Network calls)
- iText7 7.2.5 (PDF generation)
- WorkManager 2.9.0 (Background sync)
- Encrypted SharedPreferences (Session management)

## Project Structure
```
app/src/main/java/com/p4mindset/tutorials/
├── presentation/          # ViewModels (17 total)
│   ├── student/          # Student list & add/edit
│   ├── teacher/          # Teacher list & add/edit
│   ├── batch/            # Batch list & add/edit
│   ├── fee/              # Fee management
│   ├── expense/          # Expense list & add/edit
│   ├── attendance/       # Attendance marking
│   ├── recovery/         # Soft delete recovery
│   ├── dashboard/        # Home screen with sync
│   ├── login/            # Authentication
│   ├── audit/            # Hard delete audit
│   └── reports/          # Report generation
├── data/                  # Repositories (4 total)
│   ├── StudentRepository
│   ├── TeacherRepository
│   ├── BatchRepository
│   └── ExpenseRepository
├── di/                    # Hilt modules
├── sync/                  # Sync management
├── api/                   # Retrofit API definitions
└── *.kt                   # Activities, Entities, DAOs
```

## Build & Run

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 11 or higher
- Android SDK 34

### Build Commands
```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Run tests
./gradlew test
```

### Configuration
API base URL can be configured in `app/build.gradle.kts`:
- Debug: `https://cims-backend-stgz.onrender.com/`
- Release: `https://cims-backend-stgz.onrender.com/`

## Database Schema
- **Version**: 11
- **Entities**: Student, Teacher, Batch, FeeRecord, Expense, Attendance
- **Migrations**: All tracked in `app/schemas/`
- **Soft Delete**: All entities support isDeleted flag

## Key Patterns

### MVVM Structure
```kotlin
@AndroidEntryPoint
class XyzActivity : BaseNavigationActivity() {
    private val viewModel: XyzViewModel by viewModels()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupObservers()
    }
}

@HiltViewModel
class XyzViewModel @Inject constructor(
    private val repository: XyzRepository
) : ViewModel() {
    sealed class UiState {
        object Loading : UiState()
        data class Success(val data: T) : UiState()
        data class Error(val message: String) : UiState()
    }
}
```

### Repository Pattern
```kotlin
class XyzRepository @Inject constructor(
    private val dao: AppDao,
    private val apiService: ApiService
) {
    suspend fun saveXyz(item: Xyz): ResultWrapper<Xyz> {
        // API-first: Try API, fallback to local
        return apiFirst { apiService.createXyz(item) }
            ?: localSave { dao.insertXyz(item) }
    }
}
```

## Testing
- **Unit Tests**: ViewModels and Repositories
- **Integration Tests**: Critical user flows
- **UI Tests**: Espresso for key scenarios
- **Target Coverage**: 60%

## Security
- ✅ Encrypted SharedPreferences for tokens
- ✅ ProGuard enabled for release builds
- ✅ No hardcoded credentials (use BuildConfig)
- ✅ API token-based authentication

## Performance
- **Build Time**: ~60 seconds (clean build)
- **APK Size**: ~8 MB (release)
- **Min Memory**: 512 MB RAM
- **Database**: Indexed for fast queries

## Documentation
- **Main Docs**: `MVVM_MIGRATION_100_PERCENT_COMPLETE.md` - Complete architecture overview
- **Cleanup**: `CLEANUP_SUMMARY.md` - Recent codebase cleanup
- **Archive**: `docs/archive/` - Historical implementation docs

## Changelog

### v1.0.0 (Current)
- ✅ 100% MVVM migration complete
- ✅ 17 ViewModels implemented
- ✅ 4 Repositories created
- ✅ Hilt DI integrated
- ✅ Soft delete system
- ✅ PDF receipt generation
- ✅ Two-way API sync
- ✅ Navigation drawer
- ✅ Material Design theme

## Contributing
1. Follow MVVM pattern for all new features
2. Use Hilt for dependency injection
3. Write unit tests for ViewModels
4. Follow existing code style
5. Update documentation

## License
Proprietary - P4 Mindset Tutorials

## Support
For issues or questions, contact the development team.

---

**Status**: Production Ready  
**Last Updated**: 2026-04-07  
**Build**: Passing ✅
