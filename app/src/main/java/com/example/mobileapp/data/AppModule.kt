package com.example.mobileapp.data

import android.content.Context
import android.net.ConnectivityManager
import android.os.SystemClock
import androidx.room.Room
import com.example.mobileapp.BuildConfig
import com.example.mobileapp.canReachLocalServer
import com.example.mobileapp.core.security.RefreshTokenStore
import com.example.mobileapp.core.database.PublicListingsCache
import com.example.mobileapp.core.security.SessionManager
import com.example.mobileapp.domain.ServiceStatusRepository
import com.example.mobileapp.domain.PublicVacancyRepository
import com.example.mobileapp.domain.StaffVacancyRepository
import com.example.mobileapp.domain.CandidateApplicationRepository
import com.example.mobileapp.domain.StaffApplicationRepository
import com.example.mobileapp.domain.RecruitingDirectoryRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
internal object AppModule {
    @Provides
    @Singleton
    fun json(): Json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    fun transport(json: Json): ApiTransport = ApiTransport(apiTransport(BuildConfig.API_BASE_URL, json))

    @Provides
    fun status(transport: ApiTransport, @ApplicationContext context: Context): ServiceStatusRepository {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        return ApiServiceStatusRepository(transport.retrofit?.create(HealthApi::class.java)) {
            connectivity.activeNetwork != null
        }
    }

    @Provides
    @Singleton
    fun publicVacancies(transport: ApiTransport, @ApplicationContext context: Context): PublicVacancyRepository {
        val database = Room.databaseBuilder(context, PublicListingsCache::class.java, "public-listings.db")
            .addMigrations(PublicListingsCache.migration1To2)
            .build()
        return ApiPublicVacancyRepository(
            transport.retrofit?.create(PublicVacancyApi::class.java), database.listings(),
            BuildConfig.API_BASE_URL, Dispatchers.IO, System::currentTimeMillis,
        ) { canReachLocalServer(context) }
    }

    @Provides
    @Singleton
    fun staffVacancies(transport: ApiTransport, session: SessionManager, json: Json, @ApplicationContext context: Context): StaffVacancyRepository =
        ApiStaffVacancyRepository(transport.retrofit?.create(StaffVacancyApi::class.java), session, json, Dispatchers.IO) {
            canReachLocalServer(context)
        }

    @Provides
    @Singleton
    fun applicationRepository(
        transport: ApiTransport, session: SessionManager, json: Json, @ApplicationContext context: Context,
    ): ApiApplicationRepository =
        ApiApplicationRepository(transport.retrofit?.create(ApplicationApi::class.java), session, json, Dispatchers.IO) {
            canReachLocalServer(context)
        }

    @Provides
    fun candidateApplications(repository: ApiApplicationRepository): CandidateApplicationRepository = repository

    @Provides
    fun staffApplications(repository: ApiApplicationRepository): StaffApplicationRepository = repository

    @Provides
    fun recruitingDirectory(repository: ApiApplicationRepository): RecruitingDirectoryRepository = repository

    @Provides
    @Singleton
    fun session(transport: ApiTransport, json: Json, @ApplicationContext context: Context): SessionManager =
        SessionManager(
            ApiAuthRepository(transport.retrofit?.create(AuthApi::class.java), json, Dispatchers.IO) {
                canReachLocalServer(context)
            },
            RefreshTokenStore(context, BuildConfig.API_BASE_URL),
            SystemClock::elapsedRealtime,
        )
}

internal class ApiTransport(val retrofit: Retrofit?)
