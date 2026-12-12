package com.vivek.agriflow.service

import com.vivek.agriflow.entity.UserEntity
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val farmRepository: FarmRepository,
) {
    fun getUser(userId: String): UserEntity =
        userRepository.findById(userId).orElseThrow { IllegalArgumentException("User not found") }

    @Transactional
    fun updateProfile(userId: String, name: String, farmName: String?, state: String?, district: String?): UserEntity {
        val user = getUser(userId)
        user.name = name
        val updated = userRepository.save(user)

        if (user.farmId != null && (farmName != null || state != null || district != null)) {
            farmRepository.findById(user.farmId!!).ifPresent { farm ->
                farmName?.let { farm.name = it }
                state?.let { farm.state = it }
                district?.let { farm.district = it }
                farmRepository.save(farm)
            }
        }

        return updated
    }
}
