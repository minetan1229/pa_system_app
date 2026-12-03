package com.patoolbox.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * ツールカタログの不変条件を守るためのテスト。
 * テーブルは手で編集するので、うっかり壊したらここで落ちるようにしている。
 */
class ToolIdTest {

    @Test
    fun `カタログは39ツールある`() {
        assertThat(ToolId.entries).hasSize(39)
    }

    @Test
    fun `全ツールが実装済みである`() {
        assertThat(ToolId.entries.all { it.implemented }).isTrue()
    }

    @Test
    fun `バッジは4文字以内で空でない`() {
        ToolId.entries.forEach { tool ->
            assertThat(tool.badge).isNotEmpty()
            assertThat(tool.badge.length).isAtMost(4)
        }
    }

    @Test
    fun `バッジはカテゴリ内で重複しない`() {
        ToolCategory.entries.forEach { category ->
            val badges = ToolId.entries.filter { it.category == category }.map { it.badge }
            assertThat(badges).containsNoDuplicates()
        }
    }

    @Test
    fun `全カテゴリにツールがある`() {
        ToolCategory.entries.forEach { category ->
            assertThat(ToolId.entries.any { it.category == category }).isTrue()
        }
    }

    @Test
    fun `fromIdOrNull は enum 名で引ける`() {
        assertThat(ToolId.fromIdOrNull("SPL_METER")).isEqualTo(ToolId.SPL_METER)
        assertThat(ToolId.fromIdOrNull("NOPE")).isNull()
    }
}
