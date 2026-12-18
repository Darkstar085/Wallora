package com.darkstar.wallora.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeGeometryTest {
    @Test
    fun concentricCornerRadiusRespectsPaddingBorderAndFloor() {
        assertEquals(16.dp, concentricCornerRadius(outer = 20.dp, padding = 4.dp))
        assertEquals(15.15.dp.value, concentricCornerRadius(outer = 20.dp, padding = 4.dp, border = 0.85.dp).value, 0.001f)
        assertEquals(10.dp, concentricCornerRadius(outer = 20.dp, padding = 14.dp))
        assertEquals(20.dp, concentricCornerRadius(outer = 20.dp, padding = (-4).dp))
    }
}
