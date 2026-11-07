package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test

class EchoRulesTest {
    private fun hero() = FallenHeroSnapshot("run-1", "Лис", 3, 150f, 30f, 180f, 2, 2, 2, 45)

    @Test fun `next run inherits real build and stronger upgrades change attacks`() {
        val original = EchoRules.combatFor(hero())
        val upgraded = EchoRules.combatFor(hero().copy(maxHp = 250f, damage = 45f, bladeLevel = 5, fireballLevel = 5, riftLevel = 5))
        assertTrue(upgraded.maxHp > original.maxHp)
        assertTrue(upgraded.meleeDamage > original.meleeDamage)
        assertTrue(upgraded.meleeRadius > original.meleeRadius)
        assertTrue(upgraded.projectileInterval < original.projectileInterval)
        assertTrue(upgraded.dashInterval < original.dashInterval)
    }

    @Test fun `corrupt snapshots cannot poison physics and late builds stay dodgeable`() {
        val broken = hero().copy(maxHp = Float.NaN, damage = Float.POSITIVE_INFINITY, moveSpeed = Float.NEGATIVE_INFINITY, bladeLevel = Int.MAX_VALUE)
        val result = EchoRules.combatFor(broken)
        assertTrue(result.maxHp.isFinite())
        assertTrue(result.meleeDamage.isFinite())
        assertTrue(result.speed in 65f..135f)
        assertTrue(result.meleeRadius <= 110f)
        val extreme = EchoRules.combatFor(hero().copy(maxHp = Float.MAX_VALUE, damage = Float.MAX_VALUE, moveSpeed = Float.MAX_VALUE))
        assertTrue(extreme.maxHp <= 910f)
        assertTrue(extreme.meleeDamage <= 24f)
        assertTrue(extreme.contactDamagePerSecond <= 18f)
    }

    @Test fun `echo appears once after grace period and does not stack with biome bosses`() {
        assertFalse(EchoRules.shouldSpawn(17.99f, false, false))
        assertTrue(EchoRules.shouldSpawn(18f, false, false))
        assertFalse(EchoRules.shouldSpawn(100f, true, false))
        assertFalse(EchoRules.shouldSpawn(100f, false, true))
        assertFalse(EchoRules.shouldSpawn(Float.NaN, false, false))
    }

    @Test fun `duplicate summary or recreated host cannot award a run twice`() {
        var balance = 0
        val firstHost = RunRewardGate()
        assertTrue(firstHost.deliverOnce("run-1") { balance += 3 })
        assertFalse(firstHost.deliverOnce("run-1") { balance += 3 })
        val recreatedHost = RunRewardGate(firstHost.snapshot())
        assertFalse(recreatedHost.deliverOnce("run-1") { balance += 3 })
        assertEquals(3, balance)
    }

    @Test fun `bounded receipts always keep the newest delivered run regardless of ID sort order`() {
        val gate = RunRewardGate((1..100).map { "zzz-$it" }.toSet())
        assertTrue(gate.deliverOnce("aaa-new") {})
        assertEquals(100, gate.snapshot().size)
        assertTrue("aaa-new" in gate.snapshot())
        assertFalse(RunRewardGate(gate.snapshot()).deliverOnce("aaa-new") {})
    }

    @Test fun `failed delivery can retry while blank result IDs cannot earn rewards`() {
        val gate = RunRewardGate()
        runCatching { gate.deliverOnce("run-2") { error("storage failed") } }
        assertTrue(gate.deliverOnce("run-2") {})
        assertFalse(gate.deliverOnce("") { error("blank IDs must not deliver") })
    }
}
