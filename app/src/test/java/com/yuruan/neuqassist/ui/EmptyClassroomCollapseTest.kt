package com.yuruan.neuqassist.ui

import com.yuruan.neuqassist.data.BuildingGroup
import com.yuruan.neuqassist.ui.screens.ClassroomCollapseHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmptyClassroomCollapseTest {

    @Test
    fun toggleSingleBuilding_leavesOtherBuildingsUntouched() {
        var collapsed = emptySet<String>()
        collapsed = ClassroomCollapseHelper.toggleKey(collapsed, "工学馆")
        assertTrue("工学馆" in collapsed)
        assertFalse("科技楼" in collapsed)

        collapsed = ClassroomCollapseHelper.toggleKey(collapsed, "科技楼")
        assertEquals(setOf("工学馆", "科技楼"), collapsed)

        collapsed = ClassroomCollapseHelper.toggleKey(collapsed, "工学馆")
        assertEquals(setOf("科技楼"), collapsed)
    }

    @Test
    fun floorCollapseKey_isolatesSameFloorAcrossDifferentBuildings() {
        val gxg3 = ClassroomCollapseHelper.floorCollapseKey("工学馆", "3层")
        val kjl3 = ClassroomCollapseHelper.floorCollapseKey("科技楼", "3层")
        assertNotEquals(gxg3, kjl3)

        var collapsedFloors = ClassroomCollapseHelper.toggleKey(emptySet(), gxg3)
        assertTrue(gxg3 in collapsedFloors)
        assertFalse(kjl3 in collapsedFloors)

        collapsedFloors = ClassroomCollapseHelper.toggleKey(collapsedFloors, gxg3)
        assertTrue(collapsedFloors.isEmpty())
    }

    @Test
    fun toggleAllBuildings_handlesEmptyPartialAndFullCollapseStates() {
        assertTrue(ClassroomCollapseHelper.toggleAllBuildings(emptyList(), emptySet()).isEmpty())
        assertFalse(ClassroomCollapseHelper.areAllBuildingsCollapsed(emptyList(), emptySet()))

        val groups = listOf(
            BuildingGroup(building = "工学馆"),
            BuildingGroup(building = "基础楼"),
            BuildingGroup(building = "科技楼")
        )

        // 部分折叠 -> 点击全部收起 -> 全部收起
        val partial = setOf("工学馆")
        assertFalse(ClassroomCollapseHelper.areAllBuildingsCollapsed(groups, partial))
        val all = ClassroomCollapseHelper.toggleAllBuildings(groups, partial)
        assertEquals(setOf("工学馆", "基础楼", "科技楼"), all)
        assertTrue(ClassroomCollapseHelper.areAllBuildingsCollapsed(groups, all))

        // 全部折叠 -> 再次点击 -> 全部展开（清空集合）
        val expanded = ClassroomCollapseHelper.toggleAllBuildings(groups, all)
        assertTrue(expanded.isEmpty())
        assertFalse(ClassroomCollapseHelper.areAllBuildingsCollapsed(groups, expanded))
    }
}
