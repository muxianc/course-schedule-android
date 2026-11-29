package com.example.courseschedule.data.repository

import java.time.LocalDate

data class SemesterProfile(
    val id: Long,
    val name: String,
    val startDate: LocalDate
)
