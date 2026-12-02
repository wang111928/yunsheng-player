package com.litemusic.shared.util

import androidx.compose.runtime.Immutable

/**
 * 音质档位。对齐网易云客户端当前可用的完整档位：
 * 标准 / 较高 / 极高 / 无损 / Hi-Res / 沉浸环绕声 / 臻音全景声 / 超清母带。
 *
 * 仅用 `br` 无法区分高阶档位（如 jymaster 与 sky 都会返回相近的码率），
 * 因此同时保存服务端 `level` 字符串；请求时两者都发送。
 */
@Immutable
enum class Quality(
    val label: String,
    val br: Int,
    val code: String,
    val level: String,
    /** 需要黑胶/VIP 才能解析，界面显示 VIP 徽标。 */
    val vipOnly: Boolean,
    /** 官方音质选择页的副标题。 */
    val description: String,
) {
    STANDARD("标准", 128000, "128K", "standard", false, "128kbps"),
    HIGH("较高", 192000, "192K", "higher", false, "192kbps"),
    EXHIGH("极高", 320000, "320K", "exhigh", false, "最高 320kbps"),
    LOSSLESS("无损", 999000, "FLAC", "lossless", true, "高保真无损音质，最高 48kHz/16bit"),
    HIRES("Hi-Res", 1900000, "Hi-Res", "hires", true, "高频细节还原与清晰沉浸感，96kHz/24bit"),
    JYEFFECT("沉浸环绕声", 5000000, "沉浸", "jyeffect", true, "环绕音感，最高 5.1 声道"),
    SKY("臻音全景声", 4000000, "全景", "sky", true, "沉浸三维空间音频，最高 7.1 声道"),
    JYMASTER("超清母带", 7000000, "母带", "jymaster", true, "极致细节 192kHz/24bit");

    fun degrade(): Quality? {
        val index = entries.indexOf(this)
        return if (index <= 0) null else entries[index - 1]
    }

    companion object {
        fun fromLevel(level: String): Quality? =
            entries.firstOrNull { it.level.equals(level, ignoreCase = true) }

        fun fromName(name: String): Quality? = entries.firstOrNull { it.name == name }

        /** 未开通会员时最高只到极高（320K），与官方客户端一致。 */
        fun maxAvailable(isVip: Boolean): Quality = if (isVip) JYMASTER else EXHIGH

        /** 音质档位由低到高的顺序下标，用于缓存择优。 */
        fun rank(q: Quality): Int = entries.indexOf(q)
    }
}
