package com.uvg.core.layout

import com.uvg.core.hid.PcKey

/** Mã hoá/giải mã cấu hình. Giải mã khoan dung: thiếu trường dùng mặc định, giá trị sai bị kẹp về miền hợp lệ. */
object Codec {
    const val VERSION = 1

    fun encodeState(s: ProfilesState): String = MiniJson.stringify(
        linkedMapOf(
            "v" to VERSION,
            "active" to s.activeId,
            "profiles" to s.profiles.map { p ->
                linkedMapOf(
                    "id" to p.id,
                    "name" to p.name,
                    "mode" to p.mode.name,
                    "scale" to p.globalScale,
                    "opacity" to p.globalOpacity,
                    "controls" to ControlType.values().associate { t ->
                        val c = p.control(t)
                        t.name to linkedMapOf(
                            "x" to c.cx, "y" to c.cy, "size" to c.sizeScale,
                            "opacity" to c.opacity, "visible" to c.visible,
                        )
                    },
                    "pcControls" to p.pcControls.map { pc ->
                        linkedMapOf(
                            "id" to pc.id,
                            "kind" to pc.kind.name,
                            "key" to pc.key.name,
                            "label" to pc.label,
                            "x" to pc.cx,
                            "y" to pc.cy,
                            "size" to pc.sizeScale,
                            "opacity" to pc.opacity,
                            "visible" to pc.visible,
                        )
                    },
                )
            },
        )
    )

    /** Trả về null nếu JSON hỏng hoặc không có hồ sơ hợp lệ nào (caller dùng mặc định). */
    fun decodeState(json: String?): ProfilesState? {
        if (json.isNullOrBlank()) return null
        val root = try { MiniJson.parse(json) as? Map<*, *> } catch (e: IllegalArgumentException) { null } ?: return null
        val list = root["profiles"] as? List<*> ?: return null
        val seen = HashSet<String>()
        val profiles = ArrayList<Profile>()
        for (item in list) {
            val m = item as? Map<*, *> ?: continue
            val id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: continue
            if (!seen.add(id)) continue
            val name = (m["name"] as? String)?.takeIf { it.isNotBlank() } ?: "Cấu hình"
            val modeName = m["mode"] as? String
            val mode = InputMode.values().firstOrNull { it.name == modeName } ?: InputMode.GAMEPAD
            val defaults = DefaultLayouts.controls()
            val raw = m["controls"] as? Map<*, *>
            val controls = LinkedHashMap<ControlType, ControlConfig>()
            for (t in ControlType.values()) {
                val d = defaults.getValue(t)
                val c = raw?.get(t.name) as? Map<*, *>
                controls[t] = if (c == null) d else ControlConfig(
                    cx = c.f("x", d.cx), cy = c.f("y", d.cy), sizeScale = c.f("size", d.sizeScale),
                    opacity = c.f("opacity", d.opacity), visible = (c["visible"] as? Boolean) ?: d.visible,
                ).sanitized()
            }
            val pcList = ArrayList<PcControlConfig>()
            val rawPc = m["pcControls"] as? List<*>
            if (rawPc != null) {
                val seenPc = HashSet<String>()
                for (pcItem in rawPc) {
                    val pm = pcItem as? Map<*, *> ?: continue
                    val pcId = (pm["id"] as? String)?.takeIf { it.isNotBlank() } ?: continue
                    if (!seenPc.add(pcId)) continue
                    val kindName = pm["kind"] as? String
                    val kind = PcControlKind.values().firstOrNull { it.name == kindName } ?: continue
                    val keyName = pm["key"] as? String
                    val key = PcKey.values().firstOrNull { it.name == keyName } ?: PcKey.SPACE
                    val label = (pm["label"] as? String)?.takeIf { it.isNotBlank() }
                        ?: if (kind == PcControlKind.KEY) key.label else kind.defaultLabel
                    pcList.add(
                        PcControlConfig(
                            id = pcId,
                            kind = kind,
                            key = key,
                            label = label,
                            cx = pm.f("x", 0.5f),
                            cy = pm.f("y", 0.5f),
                            sizeScale = pm.f("size", 1f),
                            opacity = pm.f("opacity", 1f),
                            visible = (pm["visible"] as? Boolean) ?: true,
                        ).sanitized()
                    )
                }
            }
            profiles.add(
                Profile(
                    id = id, name = name, mode = mode,
                    globalScale = m.f("scale", 1f).coerceIn(Limits.GLOBAL_SCALE_MIN, Limits.GLOBAL_SCALE_MAX),
                    globalOpacity = m.f("opacity", Limits.DEFAULT_GLOBAL_OPACITY).coerceIn(Limits.GLOBAL_OPACITY_MIN, 1f),
                    controls = controls,
                    pcControls = pcList,
                )
            )
        }
        if (profiles.isEmpty()) return null
        val active = (root["active"] as? String)?.takeIf { a -> profiles.any { it.id == a } } ?: profiles.first().id
        return ProfilesState(profiles, active)
    }

    fun encodeSettings(s: AppSettings): String = MiniJson.stringify(
        linkedMapOf(
            "haptics" to s.haptics, "deadzone" to s.deadzone, "labels" to s.showLabels,
            "animations" to s.animations, "bubbleRight" to s.bubbleRight, "bubbleY" to s.bubbleY,
        )
    )

    fun decodeSettings(json: String?): AppSettings {
        if (json.isNullOrBlank()) return AppSettings()
        val m = try { MiniJson.parse(json) as? Map<*, *> } catch (e: IllegalArgumentException) { null } ?: return AppSettings()
        val d = AppSettings()
        return AppSettings(
            haptics = (m["haptics"] as? Boolean) ?: d.haptics,
            deadzone = m.f("deadzone", d.deadzone).coerceIn(0f, Limits.DEADZONE_MAX),
            showLabels = (m["labels"] as? Boolean) ?: d.showLabels,
            animations = (m["animations"] as? Boolean) ?: d.animations,
            bubbleRight = (m["bubbleRight"] as? Boolean) ?: d.bubbleRight,
            bubbleY = m.f("bubbleY", d.bubbleY).coerceIn(0f, 1f),
        )
    }

    private fun Map<*, *>.f(key: String, def: Float): Float {
        val v = (this[key] as? Number)?.toFloat() ?: return def
        return if (v.isNaN() || v.isInfinite()) def else v
    }
}
