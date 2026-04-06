# Neon PostgreSQL Database Deployment

## ✅ Deployment Complete

Successfully migrated the CIMS backend API from local PostgreSQL to Neon cloud database.

## Database Details

- **Provider**: Neon (Serverless PostgreSQL)
- **Region**: ap-southeast-1 (Singapore)
- **Host**: `ep-spring-cloud-a1uaqtp7-pooler.ap-southeast-1.aws.neon.tech`
- **Database**: `cims`
- **User**: `cims_user`
- **Connection**: SSL required

## Deployed Tables

All database tables have been successfully created:

### Core Tables
1. **users** - Authentication and user management
   - Columns: id, username, email, hashed_password, full_name, role, is_active, is_deleted, deleted_at, created_at, updated_at, last_login_at

2. **schools** - School master data
   - Columns: id, school_name, address, pincode, is_deleted, deleted_at, created_at, updated_at, device_id, last_synced_at

3. **teachers** - Teacher information
   - Columns: id, name, subject, contact_number, salary, date_of_joining, is_deleted, deleted_at, created_at, updated_at, device_id, last_synced_at

4. **batches** - Batch/class information
   - Columns: id, name, time, teacher_id (FK), is_deleted, deleted_at, created_at, updated_at, device_id, last_synced_at

5. **students** - Student information
   - Columns: id, roll_number, name, contact_number, total_fees, paid_fees, batch_id (FK), payment_mode, installment_type, referred_by, board, school_id (FK), is_deleted, deleted_at, created_at, updated_at, device_id, last_synced_at

6. **fee_records** - Fee payment transactions
   - Columns: id, student_id (FK), amount_paid, payment_method, date, receipt_id, remarks, is_deleted, deleted_at, created_at, device_id, last_synced_at

7. **attendance** - Student attendance records
   - Columns: id, student_id (FK), date, is_present, is_deleted, deleted_at, created_at, device_id, last_synced_at

8. **sync_logs** - Sync operation tracking
   - Columns: id, device_id, entity_type, entity_id, operation, synced_at, status, error_message

9. **alembic_version** - Migration version tracking

## Migration History

Applied migrations in order:
1. `20260323_000001` - Initial schema (teachers, batches, students, fee_records, attendance)
2. `20260323_000002` - Add users table
3. `20260401_000003` - Add board column to students
4. `20260401_000004` - Add schools table
5. `20260401_000005` - Add school_id to students

## Backend Configuration

Updated `.env` file:
```env
DATABASE_URL=postgresql://cims_user:npg_8F3puoDUrWGf@ep-spring-cloud-a1uaqtp7-pooler.ap-southeast-1.aws.neon.tech/cims?sslmode=require
```

## Verification

Backend API tested and verified:
- ✅ Health check: http://localhost:8000/health → `{"status":"healthy"}`
- ✅ Schools API: http://localhost:8000/api/schools/ → Working
- ✅ Teachers API: http://localhost:8000/api/teachers/ → Working
- ✅ Batches API: http://localhost:8000/api/batches/ → Working
- ✅ Students API: http://localhost:8000/api/students/ → Working
- ✅ Test school created successfully

## API Endpoints

Backend running at: **http://localhost:8000**

### Available Endpoints:
- `/api/auth/*` - Authentication
- `/api/schools/*` - School management
- `/api/teachers/*` - Teacher management
- `/api/batches/*` - Batch management
- `/api/students/*` - Student management
- `/api/fee-records/*` - Fee records
- `/api/attendance/*` - Attendance tracking
- `/api/sync/*` - Data synchronization
- `/docs` - API documentation (Swagger UI)

## Android App Configuration

Current API base URL in `RetrofitClient.kt`:
```kotlin
private const val BASE_URL = "http://10.0.2.2:8000/"  // For emulator (localhost)
// private const val BASE_URL = "http://192.168.29.126:8000/"  // For physical device (local network)
```

**Note**: The Android app currently points to localhost. To connect to the cloud backend:

### Option 1: Deploy Backend to Cloud (Recommended)
Deploy the backend API to a cloud service (Render, Railway, Heroku, etc.) and update the BASE_URL:
```kotlin
private const val BASE_URL = "https://your-backend-url.com/"
```

### Option 2: Use ngrok for Testing
Expose local backend via ngrok:
```bash
ngrok http 8000
```
Then update BASE_URL with the ngrok URL.

## Database Connection String (for reference)

**SQLAlchemy format** (used in backend):
```
postgresql://cims_user:npg_8F3puoDUrWGf@ep-spring-cloud-a1uaqtp7-pooler.ap-southeast-1.aws.neon.tech/cims?sslmode=require
```

**JDBC format**:
```
jdbc:postgresql://ep-spring-cloud-a1uaqtp7-pooler.ap-southeast-1.aws.neon.tech/cims?user=cims_user&password=npg_8F3puoDUrWGf&sslmode=require&channelBinding=require
```

## Important Notes

1. **SSL Required**: The Neon database requires SSL connections
2. **Connection Pooling**: Using pooler endpoint for better connection management
3. **Backup**: Neon provides automatic backups and point-in-time recovery
4. **Free Tier**: Check Neon limits for your plan (compute hours, storage, etc.)
5. **Security**: Database credentials are in `.env` file - keep it secure and never commit to Git

## Next Steps

1. **Seed Initial Data**: Add schools, teachers, batches using API
   - See `API_EXAMPLES.md` for curl commands
   - Or use the API docs at http://localhost:8000/docs

2. **Test Android Sync**: 
   - Ensure backend is accessible from Android device/emulator
   - Test data synchronization

3. **Deploy Backend to Production** (Optional):
   - Deploy to Render, Railway, or similar service
   - Update Android app BASE_URL to production URL
   - Set up CI/CD for automatic deployments

## Monitoring

Access Neon dashboard for:
- Database metrics
- Query performance
- Connection statistics
- Storage usage
- Backup management

## Troubleshooting

**Connection Issues:**
- Verify SSL mode is enabled
- Check if backend can reach the database (firewall/network)
- Verify credentials in .env file

**Migration Issues:**
```bash
# Check current migration
cd C:/android/cims_backend
./venv/Scripts/alembic.exe current

# View migration history
./venv/Scripts/alembic.exe history

# Rollback if needed (be careful!)
./venv/Scripts/alembic.exe downgrade -1
```

## Success Indicators

✅ All 5 migrations applied successfully  
✅ All 9 tables created in Neon database  
✅ Backend server running and connected to Neon  
✅ API endpoints responding correctly  
✅ Test data creation working  

Database deployment complete! 🎉
