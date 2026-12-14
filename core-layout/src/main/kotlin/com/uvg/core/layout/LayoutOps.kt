package com.uvg.core.layout

import java.util.UUID

/** Các phép biến đổi thuần trên hồ sơ/danh sách hồ sơ (dễ kiểm thử, UI chỉ gọi lại). */
object LayoutOps {
    fun withControl(p: Profile, t: ControlType, f: (ControlConfig) -> ControlConfig): Profile {
        val m = LinkedHashMap(p.controls)
        for (type in ControlType.values()) if (type !in m) m[type] = p.control(type)
        m[t] = f(p.control(t)).sanitized()
        return p.copy(controls = m)
    }

    fun setMode(p: Profile, mode: InputMode): Profile {
        if (mode == InputMode.PC && p.pcControls.isEmpty()) {
            return p.copy(mode = mode, pcControls = DefaultLayouts.pcControls())
        }
        return p.copy(mode = mode)
    }

    fun addPcControl(p: Profile, c: PcControlConfig): Profile {
        val clean = c.sanitized()
        return p.copy(pcControls = p.pcControls + clean)
    }

    fun withPcControl(p: Profile, id: String, f: (PcControlConfig) -> PcControlConfig): Profile =
        p.copy(pcControls = p.pcControls.map { if (it.id == id) f(it).sanitized() else it })

    fun removePcControl(p: Profile, id: String): Profile =
        p.copy(pcControls = p.pcControls.filter { it.id != id })

    /** Co/giãn khoảng cách của [types] quanh trọng tâm của chúng, từ trạng thái [base]. */
    fun spread(base: Profile, types: Collection<ControlType>, factor: Float): Profile {
        if (types.isEmpty()) return base
        val f = factor.coerceIn(Limits.SPACING_MIN, Limits.SPACING_MAX)
        val cs = types.map { base.control(it) }
        val mx = cs.map { it.cx }.average().toFloat()
        val my = cs.map { it.cy }.average().toFloat()
        var out = base
        for (t in types) out = withControl(out, t) { c -> c.copy(cx = mx + (c.cx - mx) * f, cy = my + (c.cy - my) * f) }
        return out
    }

    fun resetLayout(p: Profile): Profile = when (p.mode) {
        InputMode.GAMEPAD -> p.copy(globalScale = 1f, globalOpacity = Limits.DEFAULT_GLOBAL_OPACITY, controls = DefaultLayouts.controls())
        InputMode.PC -> p.copy(globalScale = 1f, globalOpacity = Limits.DEFAULT_GLOBAL_OPACITY, pcControls = DefaultLayouts.pcControls())
    }

    fun newId(): String = UUID.randomUUID().toString().take(8)

    fun uniqueName(existing: Collection<String>, desired: String): String {
        val base = desired.trim().ifEmpty { "Cấu hình" }
        if (base !in existing) return base
        var i = 2
        while ("$base ($i)" in existing) i++
        return "$base ($i)"
    }

    fun setActive(s: ProfilesState, id: String): ProfilesState =
        if (s.profiles.any { it.id == id }) s.copy(activeId = id) else s

    fun updateProfile(s: ProfilesState, p: Profile): ProfilesState =
        s.copy(profiles = s.profiles.map { if (it.id == p.id) p else it })

    fun add(s: ProfilesState, p: Profile, activate: Boolean = true): ProfilesState {
        val named = p.copy(name = uniqueName(s.profiles.map { it.name }, p.name))
        return ProfilesState(s.profiles + named, if (activate) named.id else s.activeId)
    }

    fun create(s: ProfilesState, name: String): ProfilesState =
        add(s, DefaultLayouts.profile(newId(), name))

    fun duplicate(s: ProfilesState, id: String): ProfilesState {
        val src = s.profiles.firstOrNull { it.id == id } ?: return s
        return add(s, src.copy(id = newId(), name = src.name + " (bản sao)"))
    }

    fun rename(s: ProfilesState, id: String, name: String): ProfilesState {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return s
        val others = s.profiles.filter { it.id != id }.map { it.name }
        return updateProfile(s, (s.profiles.firstOrNull { it.id == id } ?: return s).copy(name = uniqueName(others, trimmed)))
    }

    /** Không cho xoá hồ sơ cuối cùng. Nếu xoá hồ sơ đang dùng thì chuyển sang hồ sơ đầu tiên còn lại. */
    fun remove(s: ProfilesState, id: String): ProfilesState {
        if (s.profiles.size <= 1) return s
        val rest = s.profiles.filter { it.id != id }
        if (rest.size == s.profiles.size) return s
        return ProfilesState(rest, if (s.activeId == id) rest.first().id else s.activeId)
    }
}
