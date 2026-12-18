package com.example

import com.example.data.model.DirectoryEntry
import com.example.data.model.SavedContact
import com.example.data.repository.UserRepository
import com.example.ui.screens.buildDirectorySections
import com.example.ui.screens.filterDeviceContactsLocal
import com.example.ui.screens.filterVybContactsLocal
import com.example.ui.viewmodel.DevicePhoneContact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectoryContactsSearchTest {

    @Test
    fun phoneNormalizationMatchesAcrossAllCostaRicaFormats() {
        val formats = listOf(
            "8888-8888",
            "88888888",
            "+506 8888 8888",
            "+506 8888-8888",
            "(506) 8888-8888",
            "50688888888",
            "00506 8888 8888"
        )
        formats.forEach { raw ->
            assertEquals("Failed for $raw", "88888888", UserRepository.extractCanonicalPhoneKey(raw))
            assertEquals("Failed CR normalize for $raw", "88888888", UserRepository.normalizeCrPhone(raw))
            assertTrue(
                "Expected phone_88888888 key for $raw",
                UserRepository.buildDirectorySearchKeys(raw).contains("phone_88888888")
            )
        }
    }

    @Test
    fun directorySearchKeysSupportAccentedNamesUsernamesAndPhones() {
        val nameKeys = UserRepository.buildDirectorySearchKeys("José Pérez")
        assertTrue(nameKeys.contains("user_joseperez"))
        assertTrue(nameKeys.contains("user_jose_perez"))
        assertTrue(nameKeys.contains("user_jose"))

        val handleKeys = UserRepository.buildDirectorySearchKeys("@Maria_CR")
        assertTrue(handleKeys.contains("user_maria_cr"))

        val phoneKeys = UserRepository.buildDirectorySearchKeys("+506 (7012) 3456")
        assertEquals(listOf("phone_70123456"), phoneKeys)
    }

    @Test
    fun buildDirectorySectionsPreservesAllDeviceContactsWithoutTruncation() {
        val deviceContacts = (1..65).map { idx ->
            val suffix = idx.toString().padStart(4, '0')
            val digits = "8800$suffix"
            DevicePhoneContact(
                name = "Contacto Agenda $idx",
                displayPhone = "+506 8800-$suffix",
                rawPhone = "+506 8800 $suffix",
                canonicalPhoneKey = digits,
                lookupKeys = listOf(digits)
            )
        }
        val savedContacts = listOf(
            SavedContact(
                id = "uid_1",
                contactUid = "uid_1",
                displayName = "Sofía Vargas",
                username = "sofia_v",
                sinpePhone = "+506 8800-0001"
            )
        )
        val matchedInFirebase = mapOf(
            "88000002" to DirectoryEntry(
                uid = "uid_2",
                displayName = "Carlos Rojas",
                username = "carlos_r",
                entryType = "phone"
            ),
            "88000003" to DirectoryEntry(
                uid = "uid_self",
                displayName = "Yo Mismo",
                username = "yo_mismo",
                entryType = "phone"
            )
        )

        val split = buildDirectorySections(
            savedContacts = savedContacts,
            deviceContacts = deviceContacts,
            matchedByPhoneKey = matchedInFirebase,
            currentUserId = "uid_self"
        )

        // uid_1 (saved) + uid_2 (matched from phonebook); uid_self excluded
        assertEquals(2, split.onVybContacts.size)
        // Remaining 62 contacts preserved in full (no 8-item or 40-item cap!)
        assertEquals(62, split.inviteDeviceContacts.size)

        val sofia = split.onVybContacts.first { it.uid == "uid_1" }
        assertEquals("Contacto Agenda 1", sofia.agendaName)

        val carlos = split.onVybContacts.first { it.uid == "uid_2" }
        assertFalse(carlos.isSavedContact)
        assertEquals("Contacto Agenda 2", carlos.agendaName)
    }

    @Test
    fun localSearchFiltersContactsByAccentedNameUsernameAndAnyPhoneFormat() {
        val deviceContacts = listOf(
            DevicePhoneContact(
                name = "María José Calderón",
                displayPhone = "+506 8888-8888",
                rawPhone = "(506) 8888 8888",
                canonicalPhoneKey = "88888888",
                lookupKeys = listOf("88888888")
            ),
            DevicePhoneContact(
                name = "Andrés Solís",
                displayPhone = "+506 7123-4567",
                rawPhone = "7123-4567",
                canonicalPhoneKey = "71234567",
                lookupKeys = listOf("71234567")
            )
        )
        val savedContacts = listOf(
            SavedContact(
                id = "uid_10",
                contactUid = "uid_10",
                displayName = "Esteban Quirós",
                username = "esteban_q",
                sinpePhone = "6050-1122"
            )
        )
        val split = buildDirectorySections(
            savedContacts = savedContacts,
            deviceContacts = deviceContacts,
            matchedByPhoneKey = emptyMap(),
            currentUserId = "uid_me"
        )

        // Accent-insensitive local contact name search
        assertEquals(1, filterDeviceContactsLocal(split.inviteDeviceContacts, "maria jose").size)
        assertEquals(1, filterDeviceContactsLocal(split.inviteDeviceContacts, "calderon").size)
        assertEquals(1, filterDeviceContactsLocal(split.inviteDeviceContacts, "andres").size)

        // Flexible phone format filtering on local device contacts
        assertEquals(1, filterDeviceContactsLocal(split.inviteDeviceContacts, "8888-8888").size)
        assertEquals(1, filterDeviceContactsLocal(split.inviteDeviceContacts, "88888888").size)
        assertEquals(1, filterDeviceContactsLocal(split.inviteDeviceContacts, "+506 8888 8888").size)
        assertEquals(1, filterDeviceContactsLocal(split.inviteDeviceContacts, "7123").size)

        // VYB registered contact filtering by accent-free name, @username, and normalized phone
        assertEquals(1, filterVybContactsLocal(split.onVybContacts, "quiros").size)
        assertEquals(1, filterVybContactsLocal(split.onVybContacts, "@esteban_q").size)
        assertEquals(1, filterVybContactsLocal(split.onVybContacts, "+506 6050 1122").size)
        assertTrue(filterVybContactsLocal(split.onVybContacts, "inexistente_xyz").isEmpty())
    }
}
