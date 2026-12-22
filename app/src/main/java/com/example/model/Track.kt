package com.example.model

import androidx.annotation.DrawableRes

enum class MoodCategory(val labelTh: String, val subtitleTh: String) {
    ALL("ทั้งหมด", "รวมทุกจังหวะ"),
    FOCUS("โฟกัส", "สมาธิและความคิดสร้างสรรค์"),
    CHILL("ชิลล์", "บีทละมุนฟังสบาย"),
    ELECTRONIC("อิเล็กทรอนิกส์", "ซินธ์และจังหวะล้ำสมัย"),
    RELAX("พักผ่อน", "เสียงธรรมชาติและผ่อนคลาย"),
    NIGHT("ค่ำคืน", "บรรยากาศเมืองยามดึก")
}

enum class WorkFocusType(
    val labelTh: String,
    val descriptionTh: String,
    val defaultMood: MoodCategory,
    val preferredBpmRange: IntRange,
    val recommendAlphaPulse: Boolean
) {
    TRADING(
        labelTh = "เทรด / ดูกราฟ",
        descriptionTh = "จังหวะนิ่ง ไม่กระตุก ลดความกดดันและอารมณ์ร้อน",
        defaultMood = MoodCategory.FOCUS,
        preferredBpmRange = 64..76,
        recommendAlphaPulse = true
    ),
    DEEP_WORK(
        labelTh = "ทำงาน / โค้ด / เรียน",
        descriptionTh = "บีทสม่ำเสมอช่วยรักษาสมาธิยาวนาน",
        defaultMood = MoodCategory.FOCUS,
        preferredBpmRange = 78..90,
        recommendAlphaPulse = true
    ),
    CREATIVE(
        labelTh = "คิดไอเดีย / ออกแบบ",
        descriptionTh = "ทำนองมีสีสัน กระตุ้นความคิดสร้างสรรค์",
        defaultMood = MoodCategory.ELECTRONIC,
        preferredBpmRange = 88..106,
        recommendAlphaPulse = false
    ),
    RELAX_REST(
        labelTh = "พักสมอง / คลายเครียด",
        descriptionTh = "เนิบช้า นุ่มนวล ผ่อนคลายเต็มที่",
        defaultMood = MoodCategory.RELAX,
        preferredBpmRange = 54..66,
        recommendAlphaPulse = false
    )
}

enum class SoundStylePreference(
    val labelTh: String,
    val descriptionTh: String,
    val voices: List<SynthVoice>
) {
    WARM_LOFI(
        labelTh = "โลไฟอบอุ่น",
        descriptionTh = "เปียโนไฟฟ้าละมุนและบีทเบา ๆ",
        voices = listOf(SynthVoice.LOFI_RHODES, SynthVoice.CHILL_BASS)
    ),
    PIANO_HARP(
        labelTh = "เปียโน & พิณสบายหู",
        descriptionTh = "โน้ตใสผ่อนคลายเหมือนอยู่ห้องเงียบ",
        voices = listOf(SynthVoice.WARM_PIANO_DRONE, SynthVoice.ACOUSTIC_HARP)
    ),
    SOFT_SYNTH(
        labelTh = "ซินธ์นุ่มลื่น",
        descriptionTh = "อาร์เพจจิโอและแพดล้ำสมัยแต่ไม่แสบหู",
        voices = listOf(SynthVoice.NIGHT_PLUCK, SynthVoice.SYNTHWAVE_ARP)
    ),
    PURE_AMBIENT(
        labelTh = "แอมเบียนต์คลื่นเสียง",
        descriptionTh = "แพดเสียงนุ่มลึกไร้จังหวะรบกวน",
        voices = listOf(SynthVoice.AMBIENT_PAD, SynthVoice.WARM_PIANO_DRONE)
    )
}

enum class VolumeComfortLevel(
    val labelTh: String,
    val descriptionTh: String,
    val masterGain: Float,
    val recommendedEq: EqProfile
) {
    EAR_SAFE_SOFT(
        labelTh = "เบาถนอมแก้วหู",
        descriptionTh = "ลดเสียงแหลม ระดับนุ่มนวล ฟังต่อเนื่องได้ปลอดภัย",
        masterGain = 0.48f,
        recommendedEq = EqProfile.WARM
    ),
    RELAXED_NORMAL(
        labelTh = "ระดับผ่อนคลายพอดี",
        descriptionTh = "ดังกำลังดี สบายหู ไม่กระแทก ไม่ปวดหัว",
        masterGain = 0.66f,
        recommendedEq = EqProfile.WARM
    ),
    FOCUSED_CLEAR(
        labelTh = "ชัดเจนแต่ไม่บาดหู",
        descriptionTh = "เสียงคมชัดกำลังเหมาะสำหรับโฟกัสงาน",
        masterGain = 0.82f,
        recommendedEq = EqProfile.BALANCED
    )
}

enum class AtmosphereChoice(
    val labelTh: String,
    val descriptionTh: String
) {
    RAIN("ฝนตกเบา ๆ", "กลบเสียงรบกวนรอบข้างอย่างนุ่มนวล"),
    VINYL("แผ่นไวนิลอุ่น ๆ", "ฟีลลิ่งคาเฟ่เงียบสงบ"),
    OCEAN("คลื่นทะเล", "คลื่นซัดเบา ๆ ช่วยลดความตึงเครียด"),
    FIREPLACE("กองไฟยามค่ำ", "อบอุ่น สบายใจ เหมาะกับงานดึก"),
    NONE("เสียงดนตรีล้วน", "ไม่ต้องผสมเสียงธรรมชาติเพิ่ม")
}

data class UserSoundProfile(
    val workType: WorkFocusType = WorkFocusType.DEEP_WORK,
    val style: SoundStylePreference = SoundStylePreference.WARM_LOFI,
    val comfortLevel: VolumeComfortLevel = VolumeComfortLevel.RELAXED_NORMAL,
    val atmosphere: AtmosphereChoice = AtmosphereChoice.RAIN
)

enum class SynthVoice {
    LOFI_RHODES,
    SYNTHWAVE_ARP,
    AMBIENT_PAD,
    NIGHT_PLUCK,
    CHILL_BASS,
    ACOUSTIC_HARP,
    WARM_PIANO_DRONE
}

enum class EqProfile(val labelTh: String, val descriptionTh: String) {
    BALANCED("ปกติ", "สมดุลทุกย่านความถี่"),
    BASS_BOOST("เบสแน่น", "เพิ่มแรงปะทะย่านต่ำ"),
    WARM("นุ่มนวล", "ลดเสียงแหลม ฟังสบายหู"),
    CRISP("ใสกังวาน", "เน้นรายละเอียดเสียงสูง")
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

data class AmbientMixLevels(
    val musicVolume: Float = 0.85f,
    val rainVolume: Float = 0f,
    val vinylVolume: Float = 0f,
    val oceanVolume: Float = 0f,
    val fireplaceVolume: Float = 0f,
    val alphaFocusPulse: Boolean = false
) {
    val activeAmbientCount: Int
        get() = listOf(rainVolume, vinylVolume, oceanVolume, fireplaceVolume).count { it > 0.02f }
}

enum class MixerPreset(val labelTh: String, val levels: AmbientMixLevels) {
    PURE_MUSIC(
        "เพลงล้วน",
        AmbientMixLevels(musicVolume = 0.9f)
    ),
    RAINY_CAFE(
        "คาเฟ่ฝนตก",
        AmbientMixLevels(musicVolume = 0.8f, rainVolume = 0.45f, vinylVolume = 0.25f)
    ),
    COZY_FIRE(
        "ข้างกองไฟ",
        AmbientMixLevels(musicVolume = 0.72f, vinylVolume = 0.2f, fireplaceVolume = 0.55f)
    ),
    OCEAN_SLEEP(
        "ริมทะเลหลับลึก",
        AmbientMixLevels(musicVolume = 0.55f, oceanVolume = 0.65f)
    ),
    DEEP_FOCUS_ALPHA(
        "โฟกัสลึก",
        AmbientMixLevels(musicVolume = 0.85f, rainVolume = 0.25f, alphaFocusPulse = true)
    )
}

data class SynthRecipe(
    val rootMidi: Int,
    val chordProgression: List<List<Int>>,
    val bpm: Int,
    val voice: SynthVoice,
    val durationSec: Int
)

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val mood: MoodCategory,
    val moodTagTh: String,
    val descriptionTh: String,
    @param:DrawableRes val coverRes: Int,
    val durationSec: Int,
    val isTrending: Boolean = false,
    val recipe: SynthRecipe
)

data class MixPlaylist(
    val id: String,
    val title: String,
    val subtitleTh: String,
    val mood: MoodCategory,
    @param:DrawableRes val coverRes: Int,
    val trackIds: List<String>
)
