package com.mylearn.tracker.sync

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** The JSON the Kotlin client writes and reads, against what the TS client wrote and the backend sends. */
class ProtocolTest {
    private val json = Protocol.json

    private val itemChange = Change(
        entity = Entity.ITEM,
        key = "0b6e",
        changedAt = "2026-11-25T09:58:12.345Z",
        deleted = false,
        data = linkedMapOf(
            "planKey" to JsonPrimitive("p1"),
            "parentKey" to JsonNull,
            "name" to JsonPrimitive("Loops"),
            "completed" to JsonPrimitive(true),
            "displayOrder" to JsonPrimitive(0)
        )
    )

    @Test
    fun `a first sync request is written as JSON stringify wrote it`() {
        val req = SyncRequest(
            protocol = Protocol.PROTOCOL,
            deviceId = "6f1c",
            deviceName = null,
            epoch = null,
            since = 0,
            clientNow = "2026-11-25T10:00:00.000Z",
            changes = listOf(itemChange, Change(Entity.NOTE, "0b6e", "2026-11-25T09:59:00.000Z", true, null))
        )
        assertEquals(
            """{"protocol":1,"deviceId":"6f1c","deviceName":null,"epoch":null,"since":0,"clientNow":"2026-11-25T10:00:00.000Z",""" +
                """"changes":[{"entity":"item","key":"0b6e","changedAt":"2026-11-25T09:58:12.345Z","deleted":false,""" +
                """"data":{"planKey":"p1","parentKey":null,"name":"Loops","completed":true,"displayOrder":0}},""" +
                """{"entity":"note","key":"0b6e","changedAt":"2026-11-25T09:59:00.000Z","deleted":true,"data":null}]}""",
            json.encodeToString(SyncRequest.serializer(), req)
        )
    }

    @Test
    fun `optional request fields are written only when set`() {
        val req = SyncRequest(
            protocol = 1, deviceId = "d", deviceName = "Pixel 8", epoch = "e", since = 1234, clientNow = "t", changes = emptyList(),
            planKeys = listOf("p1"),
            forcePlans = listOf(ForcedPlan("p1", "Java", "2026-11-25T10:00:00.000Z", emptyList())),
            forceAck = listOf("p2@2026-11-24T10:00:00.000Z")
        )
        assertEquals(
            """{"protocol":1,"deviceId":"d","deviceName":"Pixel 8","epoch":"e","since":1234,"clientNow":"t","changes":[],""" +
                """"planKeys":["p1"],""" +
                """"forcePlans":[{"planKey":"p1","planName":"Java","requestedAt":"2026-11-25T10:00:00.000Z","changes":[]}],""" +
                """"forceAck":["p2@2026-11-24T10:00:00.000Z"]}""",
            json.encodeToString(SyncRequest.serializer(), req)
        )
        val split = ForcedPlan("p1", "Java", "r", emptyList(), more = false, keep = listOf("item:a"))
        assertEquals(
            """{"planKey":"p1","planName":"Java","requestedAt":"r","changes":[],"more":false,"keep":["item:a"]}""",
            json.encodeToString(ForcedPlan.serializer(), split)
        )
    }

    @Test
    fun `reads a backend response, with Jackson's explicit nulls and unknown fields`() {
        val text = """{"protocol":1,"epoch":"a2b9","reset":false,"cursor":1301,"more":false,"serverNow":"2026-11-25T10:00:00.120Z",""" +
            """"applied":12,"skipped":[{"entity":"item","key":"k","reason":"PARENT_DELETED"}],""" +
            """"conflicts":[{"entity":"note","key":"k2","resolution":"MERGED"}],""" +
            """"changes":[{"entity":"plan","key":"p","changedAt":"c","deleted":false,""" +
            """"data":{"name":"P","tag":null,"version":3,"rate":1.5}}],""" +
            """"forcePlans":null,"futureField":{"x":1}}"""
        val r = json.decodeFromString(SyncResponse.serializer(), text)
        assertEquals(1301L, r.cursor)
        assertEquals(listOf(Skipped("item", "k", "PARENT_DELETED")), r.skipped)
        assertEquals(listOf(Conflict("note", "k2", "MERGED")), r.conflicts)
        val data = r.changes[0].data!!
        assertEquals(JsonNull, data["tag"])
        assertEquals("3", data["version"]!!.content)
        assertEquals(1.5, data["rate"]!!.content.toDouble())
        assertNull(r.forcePlans)
    }

    @Test
    fun `reads forced plans with and without the split fields`() {
        val text =
            """{"protocol":1,"epoch":"e","reset":true,"cursor":0,"more":true,"serverNow":"s",""" +
                """"applied":0,"skipped":[],"conflicts":[],"changes":[],""" +
                """"forcePlans":[{"planKey":"p","planName":"N","requestedAt":"r","changes":[],"more":null,"keep":null},""" +
                """{"planKey":"q","planName":"M","requestedAt":"r2","changes":[],"more":true,"keep":["item:x"]}]}"""
        val r = json.decodeFromString(SyncResponse.serializer(), text)
        assertEquals(listOf(null, true), r.forcePlans!!.map { it.more })
        assertEquals(listOf("p@r", "q@r2"), r.forcePlans!!.map { it.id })
        assertEquals(listOf("item:x"), r.forcePlans!![1].keep)
    }

    @Test
    fun `ping and keys`() {
        assertEquals(
            Ping("learning-tracker", 1, "e"),
            json.decodeFromString(Ping.serializer(), """{"app":"learning-tracker","protocol":1,"epoch":"e"}""")
        )
        assertEquals("p@r", forcedId("p", "r"))
        assertEquals("i1" to "tag|with|bars", splitKey("i1|tag|with|bars"))
        assertThrows<IllegalArgumentException> { splitKey("|x") }
        assertThrows<IllegalArgumentException> { splitKey("x|") }
        assertThrows<IllegalArgumentException> { splitKey("x") }
        assertEquals(10, Entity.ORDER.size)
    }

    @Test
    fun `a request round-trips`() {
        val req = SyncRequest(1, "d", null, null, 0, "t", listOf(itemChange))
        assertEquals(req, json.decodeFromString(SyncRequest.serializer(), json.encodeToString(SyncRequest.serializer(), req)))
    }
}
