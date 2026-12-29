package com.orubus.exsnap

import org.junit.Assert.*
import org.junit.Test

class PortalTest {
    @Test fun allowsOnlyHttpsAndWholeDomainLabels() {
        assertTrue(Portal.accepts("https", "snapchat.com"))
        assertTrue(Portal.accepts("HTTPS", "Web.Snapchat.com."))
        assertTrue(Portal.accepts("https", "a.b.sc-cdn.net"))
        assertFalse(Portal.accepts("https", "notsnapchat.com"))
        assertFalse(Portal.accepts("https", "snapchat.com.example.org"))
        assertFalse(Portal.accepts("http", "web.snapchat.com"))
        assertFalse(Portal.accepts("file", null))
    }
}
