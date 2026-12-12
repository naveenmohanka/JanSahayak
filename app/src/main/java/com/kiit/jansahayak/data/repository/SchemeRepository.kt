
package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.model.Scheme

interface SchemeRepository {
    suspend fun getSchemes(): List<Scheme>
}
