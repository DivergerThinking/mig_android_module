package com.diverger.mig_android_sdk.support

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class EnvironmentManagerTest {
    @After
    fun restore() = EnvironmentManager.setEnvironment(true)

    @Test
    fun `production urls go through the web gateway`() {
        EnvironmentManager.setEnvironment(true)
        assertEquals("https://webesports.madridingame.es", EnvironmentManager.getOrigin())
        assertEquals("https://webesports.madridingame.es/api/member/session/", EnvironmentManager.getSessionUrl())
        assertEquals("https://webesports.madridingame.es/api/data/items/", EnvironmentManager.getBaseUrl())
        assertEquals("https://webesports.madridingame.es/api/data/assets/", EnvironmentManager.getAssetsBaseUrl())
        assertEquals("https://webesports.madridingame.es/api/data/flows/trigger/f", EnvironmentManager.getFlowTriggerUrl("f"))
    }

    @Test
    fun `pre urls use the pre origin and never the cms`() {
        EnvironmentManager.setEnvironment(false)
        assertEquals("https://premig.randomkesports.com/api/data/items/", EnvironmentManager.getBaseUrl())
        listOf(
            EnvironmentManager.getBaseUrl(), EnvironmentManager.getAssetsBaseUrl(),
            EnvironmentManager.getFilesBaseUrl(), EnvironmentManager.getSessionUrl(),
        ).forEach { assertFalse(it, it.contains("/cms")) }
    }
}
