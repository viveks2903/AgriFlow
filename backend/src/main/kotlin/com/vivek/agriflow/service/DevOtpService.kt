package com.vivek.agriflow.service

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Service

@Service
@ConditionalOnProperty(name = ["agriflow.otp.provider"], havingValue = "dev", matchIfMissing = true)
class DevOtpService : OtpService {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun sendOtp(phone: String): Boolean {
        log.info("DEV OTP for {}: 123456", phone)
        return true
    }

    override fun verifyOtp(phone: String, otp: String): Boolean {
        return otp == "123456"
    }
}
