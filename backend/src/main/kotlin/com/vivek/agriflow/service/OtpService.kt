package com.vivek.agriflow.service

interface OtpService {
    fun sendOtp(phone: String): Boolean
    fun verifyOtp(phone: String, otp: String): Boolean
}
