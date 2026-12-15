package io.github.jtayobong.homedown.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceSettingsTest {
    private val name = "a.b/a.b.service.Service"
    private val shortName = "a.b/.service.Service"

    private fun listed(services: String?) = isListed(services, name, shortName)

    @Test
    fun `finds the service by either name, alone or among others`() {
        assertTrue(listed(name))
        assertTrue(listed(shortName))
        assertTrue(listed("x.y/x.y.Other:$name"))
        assertTrue(listed("$shortName:x.y/x.y.Other"))
    }

    @Test
    fun `isn't fooled by an empty list or a similar service`() {
        assertFalse(listed(null))
        assertFalse(listed(""))
        assertFalse(listed("a.b.debug/a.b.service.Service"))
        assertFalse(listed("a.b/a.b.service.Service2"))
    }
}
