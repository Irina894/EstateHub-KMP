package ua.edu.chnu.estatehub.data.local.db

import androidx.room3.Embedded
import androidx.room3.Relation

/** 1:1 - оголошення з розширеним описом. */
data class PropertyWithDetails(
    @Embedded val property: PropertyEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["propertyId"])
    val details: PropertyDetailsEntity?,
)

/** 1:N - рієлтор зі списком своїх збережених оголошень. */
data class RealtorWithProperties(
    @Embedded val realtor: RealtorEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["realtorId"])
    val properties: List<PropertyEntity>,
)
