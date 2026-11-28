package com.yk.clash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSettingsTest {
    @Test fun defaultsApplyWhenTopLevelKeysAreAbsent() {
        val switches = NetworkSettings.readProfileSwitches("mode: rule\nproxies: []\n")
        assertFalse(switches.ipv6)
        assertTrue(switches.quic)
    }

    @Test fun readsTopLevelFlagsAndIgnoresIndentedNestedKeys() {
        val yaml = """
            dns:
              ipv6: true
            tun:
              quic: false
            ipv6: false
            allow-quic: false
        """.trimIndent()
        val switches = NetworkSettings.readProfileSwitches(yaml)
        assertFalse(switches.ipv6)
        assertFalse(switches.quic)
    }

    @Test fun quicKeyPrecedenceFollowsQuicThenAllowQuicAliases() {
        assertEquals(
            NetworkSettings.ProfileSwitches(ipv6 = true, quic = false),
            NetworkSettings.readProfileSwitches("ipv6: true\nallow_quic: true\nallow-quic: true\nquic: false\n"),
        )
        assertEquals(
            NetworkSettings.ProfileSwitches(ipv6 = false, quic = false),
            NetworkSettings.readProfileSwitches("allow_quic: true\nallow-quic: false\n"),
        )
        assertEquals(
            NetworkSettings.ProfileSwitches(ipv6 = false, quic = false),
            NetworkSettings.readProfileSwitches("allow_quic: false\n"),
        )
    }

    @Test fun handlesBomCrlfQuotesAndInlineComments() {
        val yaml = "\uFEFF\"ipv6\": 'True' # enable ipv6\r\n'quic': \"false\" # disable quic\r\n"
        val switches = NetworkSettings.readProfileSwitches(yaml)
        assertTrue(switches.ipv6)
        assertFalse(switches.quic)
    }
}
