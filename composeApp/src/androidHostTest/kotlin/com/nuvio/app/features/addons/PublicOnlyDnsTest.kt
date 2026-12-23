package com.nuvio.app.features.addons

import java.net.InetAddress
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import okhttp3.Dns

class PublicOnlyDnsTest {

    private fun dnsAnswering(vararg literals: String): Dns = Dns { _ ->
        literals.map { literal -> InetAddress.getByName(literal) }
    }

    @Test
    fun aPublicNameThatResolvesToLoopbackIsRefused() {
        val dns = PublicOnlyDns(dnsAnswering("127.0.0.1"))
        assertFailsWith<UnknownHostException> { dns.lookup("rebind.example") }
    }

    @Test
    fun privateAndLinkLocalAnswersAreDroppedAndPublicOnesKept() {
        val dns = PublicOnlyDns(dnsAnswering("192.168.1.10", "169.254.169.254", "93.184.215.14", "fd00::1"))
        assertEquals(listOf("93.184.215.14"), dns.lookup("mixed.example").map { it.hostAddress })
    }

    @Test
    fun ipv6LoopbackAndUniqueLocalAreRefused() {
        val dns = PublicOnlyDns(dnsAnswering("::1", "fc00::5"))
        assertFailsWith<UnknownHostException> { dns.lookup("v6.example") }
    }

    @Test
    fun publicIpv6IsKept() {
        val dns = PublicOnlyDns(dnsAnswering("2606:4700:4700::1111"))
        assertEquals(1, dns.lookup("cf.example").size)
    }
}
