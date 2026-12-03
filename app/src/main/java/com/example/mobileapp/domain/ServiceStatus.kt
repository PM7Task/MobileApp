package com.example.mobileapp.domain

enum class ServiceStatus {
    Available, NotConfigured, Offline, ConnectionError, Timeout, RateLimited, ServiceError, UnexpectedResponse,
}

interface ServiceStatusRepository {
    suspend fun check(): ServiceStatus
}