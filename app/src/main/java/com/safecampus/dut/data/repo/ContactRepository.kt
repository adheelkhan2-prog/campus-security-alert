package com.safecampus.dut.data.repo

import com.safecampus.dut.data.db.ContactDao
import com.safecampus.dut.data.db.EmergencyContactEntity
import com.safecampus.dut.util.Validation

class ContactRepository(private val dao: ContactDao) {
    fun forUser(userId: Long) = dao.observeForUser(userId)

    suspend fun save(contact: EmergencyContactEntity): String? {
        Validation.name(contact.name)?.let { return "Enter the contact's name" }
        Validation.phone(contact.phone)?.let { return it }
        val clean = contact.copy(name = contact.name.trim(), phone = Validation.normalisePhone(contact.phone), relationship = contact.relationship.trim())
        if (clean.id == 0L) dao.insert(clean) else dao.update(clean)
        return null
    }

    suspend fun delete(contact: EmergencyContactEntity) = dao.delete(contact)
}
