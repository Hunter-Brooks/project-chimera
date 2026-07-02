package com.projectchimera.engine.effects

enum class EffectPriority(val order: Int) {
    RESOURCE_VALIDATION(10),
    DAMAGE_CALCULATION(20),
    ARMOR_AND_BARRIER(30),
    HEALTH_MODIFICATION(40),
    DEATH_CHECK(50),
    STATUS_APPLICATION(60),
    PASSIVE_TRIGGERS(70),
    CLEANUP(80)
}
