package com.v2ray.ang

import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.fmt.OpenFluxFmt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class OpenFluxFmtTest {

    @Test
    fun roundTrip() {
        val config = ProfileItem.create(EConfigType.OPENFLUX)
        config.openfluxTransport = "yandex"
        config.openfluxUrl = "https://example.com/path?x=1"
        config.openfluxMaxToken = "token"
        config.serverPort = "1081"
        config.remarks = "test / ünïcode"

        val parsed = assertNotNull(OpenFluxFmt.parse(AppConfig.OPENFLUX + OpenFluxFmt.toUri(config)))
        assertEquals("yandex", parsed.openfluxTransport)
        assertEquals("https://example.com/path?x=1", parsed.openfluxUrl)
        assertEquals("token", parsed.openfluxMaxToken)
        assertEquals("1081", parsed.serverPort)
        assertEquals("test / ünïcode", parsed.remarks)
    }
}
