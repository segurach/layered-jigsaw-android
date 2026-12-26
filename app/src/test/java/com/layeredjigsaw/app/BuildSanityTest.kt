package com.layeredjigsaw.app

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class BuildSanityTest {
    @Test
    fun `application package and JUnit5 runner are properly wired`() {
        assertThat(BuildConfig.APPLICATION_ID).startsWith("com.kryssdev.layeredjigsaw")
    }
}
