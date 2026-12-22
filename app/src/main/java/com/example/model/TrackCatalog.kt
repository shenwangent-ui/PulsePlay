package com.example.model

import com.example.R

object TrackCatalog {

    val tracks: List<Track> = listOf(
        Track(
            id = "t_midnight_signal",
            title = "Midnight Signal",
            artist = "Kairo & The Loom",
            mood = MoodCategory.NIGHT,
            moodTagTh = "ค่ำคืน • โลไฟ 20 นาที",
            descriptionTh = "คอร์ดเปียโนไฟฟ้าอุ่น ๆ ที่ค่อย ๆ เปลี่ยนอารมณ์ตลอด 20 นาที",
            coverRes = R.drawable.img_cover_lofi,
            durationSec = 1200,
            isTrending = true,
            recipe = SynthRecipe(
                rootMidi = 57,
                chordProgression = listOf(
                    listOf(0, 3, 7, 10),
                    listOf(5, 8, 12, 15),
                    listOf(2, 5, 9, 12),
                    listOf(7, 10, 14, 17)
                ),
                bpm = 74,
                voice = SynthVoice.LOFI_RHODES,
                durationSec = 1200
            )
        ),
        Track(
            id = "t_rainy_window",
            title = "Rainy Window 02:15",
            artist = "Mellow Tapes",
            mood = MoodCategory.CHILL,
            moodTagTh = "ชิลล์ • ฝนปรอย 18 นาที",
            descriptionTh = "บีทสบายหูข้างหน้าต่างเมืองใหญ่ในคืนฝนพรำ สำหรับพักสายตา",
            coverRes = R.drawable.img_cover_lofi,
            durationSec = 1080,
            isTrending = true,
            recipe = SynthRecipe(
                rootMidi = 60,
                chordProgression = listOf(
                    listOf(0, 4, 7, 11),
                    listOf(9, 12, 16, 19),
                    listOf(5, 9, 12, 16),
                    listOf(7, 11, 14, 17)
                ),
                bpm = 78,
                voice = SynthVoice.LOFI_RHODES,
                durationSec = 1080
            )
        ),
        Track(
            id = "t_neon_highway",
            title = "Neon Highway",
            artist = "Vektor Drive",
            mood = MoodCategory.ELECTRONIC,
            moodTagTh = "ซินธ์เวฟ • 15 นาที",
            descriptionTh = "อาร์เพจจิโอซินธ์สายฟ้าสำหรับขับรถหรือโฟกัสงานช่วงดึก",
            coverRes = R.drawable.img_cover_synth,
            durationSec = 900,
            isTrending = true,
            recipe = SynthRecipe(
                rootMidi = 52,
                chordProgression = listOf(
                    listOf(0, 3, 7, 12),
                    listOf(8, 12, 15, 20),
                    listOf(10, 14, 17, 22),
                    listOf(7, 10, 14, 19)
                ),
                bpm = 108,
                voice = SynthVoice.SYNTHWAVE_ARP,
                durationSec = 900
            )
        ),
        Track(
            id = "t_aurora_drift",
            title = "Aurora Drift",
            artist = "Nordic Mist",
            mood = MoodCategory.RELAX,
            moodTagTh = "พักผ่อน • แอมเบียนต์ 25 นาที",
            descriptionTh = "คลื่นเสียงนุ่มลึกใต้แสงเหนือสำหรับการพักผ่อนและนอนหลับ",
            coverRes = R.drawable.img_cover_ambient,
            durationSec = 1500,
            isTrending = true,
            recipe = SynthRecipe(
                rootMidi = 55,
                chordProgression = listOf(
                    listOf(0, 7, 12, 16),
                    listOf(5, 12, 17, 21),
                    listOf(9, 12, 16, 21),
                    listOf(2, 7, 11, 14)
                ),
                bpm = 62,
                voice = SynthVoice.AMBIENT_PAD,
                durationSec = 1500
            )
        ),
        Track(
            id = "t_deep_flow",
            title = "Deep Flow State",
            artist = "Mono Circuit",
            mood = MoodCategory.FOCUS,
            moodTagTh = "โฟกัส • ทำงาน 25 นาที",
            descriptionTh = "จังหวะสม่ำเสมอครบ 1 รอบ Pomodoro เพื่อสมาธิที่ต่อเนื่อง",
            coverRes = R.drawable.img_hero_stage,
            durationSec = 1500,
            isTrending = true,
            recipe = SynthRecipe(
                rootMidi = 58,
                chordProgression = listOf(
                    listOf(0, 3, 7, 10),
                    listOf(7, 10, 14, 17),
                    listOf(5, 8, 12, 15),
                    listOf(3, 7, 10, 14)
                ),
                bpm = 86,
                voice = SynthVoice.NIGHT_PLUCK,
                durationSec = 1500
            )
        ),
        Track(
            id = "t_quiet_library",
            title = "Quiet Library Harp",
            artist = "Solis Strings",
            mood = MoodCategory.FOCUS,
            moodTagTh = "โฟกัส • อะคูสติก 25 นาที",
            descriptionTh = "เสียงดีดพิณนุ่มใสชวนอ่านหนังสือยาว ๆ แบบไม่รบกวนความคิด",
            coverRes = R.drawable.img_cover_ambient,
            durationSec = 1500,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = 60,
                chordProgression = listOf(
                    listOf(0, 4, 7, 12),
                    listOf(5, 9, 12, 16),
                    listOf(2, 5, 9, 14),
                    listOf(7, 11, 14, 19)
                ),
                bpm = 70,
                voice = SynthVoice.ACOUSTIC_HARP,
                durationSec = 1500
            )
        ),
        Track(
            id = "t_moonlit_piano",
            title = "Moonlit Felt Piano",
            artist = "Hana & Cloud",
            mood = MoodCategory.RELAX,
            moodTagTh = "พักผ่อน • เปียโน 30 นาที",
            descriptionTh = "เปียโนโทนอุ่นกับเสียงประสานบางเบาสำหรับช่วงเวลาเข้านอน",
            coverRes = R.drawable.img_cover_lofi,
            durationSec = 1800,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = 57,
                chordProgression = listOf(
                    listOf(0, 3, 7, 12),
                    listOf(8, 12, 15, 19),
                    listOf(3, 7, 10, 15),
                    listOf(7, 10, 14, 17)
                ),
                bpm = 58,
                voice = SynthVoice.WARM_PIANO_DRONE,
                durationSec = 1800
            )
        ),
        Track(
            id = "t_cyber_horizon",
            title = "Cyber Horizon",
            artist = "Sora Pulse",
            mood = MoodCategory.ELECTRONIC,
            moodTagTh = "อิเล็กทรอนิกส์ • 15 นาที",
            descriptionTh = "ซินธ์ล้ำยุคผสมเบสแน่น ๆ ปลุกพลังการทำงานและการสร้างสรรค์",
            coverRes = R.drawable.img_cover_synth,
            durationSec = 900,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = 54,
                chordProgression = listOf(
                    listOf(0, 3, 7, 10),
                    listOf(5, 9, 12, 17),
                    listOf(8, 12, 15, 19),
                    listOf(10, 14, 17, 22)
                ),
                bpm = 114,
                voice = SynthVoice.SYNTHWAVE_ARP,
                durationSec = 900
            )
        ),
        Track(
            id = "t_pine_lake",
            title = "Pine Lake Stillness",
            artist = "Luma Woods",
            mood = MoodCategory.RELAX,
            moodTagTh = "พักผ่อน • สงบนิ่ง 30 นาที",
            descriptionTh = "เสียงกังวานใสราวสายน้ำในหุบเขาเงียบสงบ ยาวเต็มอิ่ม 30 นาที",
            coverRes = R.drawable.img_cover_ambient,
            durationSec = 1800,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = 53,
                chordProgression = listOf(
                    listOf(0, 4, 7, 11),
                    listOf(2, 5, 9, 14),
                    listOf(7, 11, 14, 19),
                    listOf(0, 4, 7, 14)
                ),
                bpm = 60,
                voice = SynthVoice.AMBIENT_PAD,
                durationSec = 1800
            )
        ),
        Track(
            id = "t_coffee_vinyl",
            title = "Warm Espresso & Vinyl",
            artist = "Bkk Lo-Fi Club",
            mood = MoodCategory.CHILL,
            moodTagTh = "ชิลล์ • คาเฟ่ 18 นาที",
            descriptionTh = "กลมกล่อมสไตล์คาเฟ่ยามบ่ายกับเมโลดี้อบอุ่นต่อเนื่อง",
            coverRes = R.drawable.img_cover_lofi,
            durationSec = 1080,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = 62,
                chordProgression = listOf(
                    listOf(0, 4, 7, 11),
                    listOf(7, 11, 14, 17),
                    listOf(9, 12, 16, 19),
                    listOf(5, 9, 12, 16)
                ),
                bpm = 82,
                voice = SynthVoice.CHILL_BASS,
                durationSec = 1080
            )
        ),
        Track(
            id = "t_code_sprint",
            title = "Clean Code Sprint",
            artist = "Axis Studio",
            mood = MoodCategory.FOCUS,
            moodTagTh = "โฟกัส • โปรดักทีฟ 25 นาที",
            descriptionTh = "บีทคมชัดช่วยให้สมองลื่นไหลขณะเขียนโค้ดหรือวางแผน",
            coverRes = R.drawable.img_hero_stage,
            durationSec = 1500,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = 56,
                chordProgression = listOf(
                    listOf(0, 3, 7, 12),
                    listOf(5, 8, 12, 15),
                    listOf(3, 7, 10, 14),
                    listOf(7, 10, 14, 19)
                ),
                bpm = 92,
                voice = SynthVoice.NIGHT_PLUCK,
                durationSec = 1500
            )
        ),
        Track(
            id = "t_after_hours",
            title = "After Hours Echo",
            artist = "Velvet Rooftop",
            mood = MoodCategory.NIGHT,
            moodTagTh = "ค่ำคืน • เมืองหลับใหล 22 นาที",
            descriptionTh = "เบสนุ่มลึกกับซินธ์แพดสำหรับเวลาหลังเที่ยงคืน",
            coverRes = R.drawable.img_cover_synth,
            durationSec = 1320,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = 50,
                chordProgression = listOf(
                    listOf(0, 3, 7, 10),
                    listOf(8, 12, 15, 19),
                    listOf(5, 8, 12, 15),
                    listOf(7, 10, 14, 17)
                ),
                bpm = 72,
                voice = SynthVoice.CHILL_BASS,
                durationSec = 1320
            )
        ),
        Track(
            id = "t_starlight_harp",
            title = "Starlight Courtyard",
            artist = "Koto Atelier",
            mood = MoodCategory.CHILL,
            moodTagTh = "ชิลล์ • พิณกลางคืน 20 นาที",
            descriptionTh = "เมโลดี้สายดีดละมุนหูสำหรับช่วงเย็นหลังเลิกงาน",
            coverRes = R.drawable.img_cover_ambient,
            durationSec = 1200,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = 55,
                chordProgression = listOf(
                    listOf(0, 4, 7, 11),
                    listOf(4, 7, 11, 14),
                    listOf(9, 12, 16, 19),
                    listOf(7, 11, 14, 17)
                ),
                bpm = 68,
                voice = SynthVoice.ACOUSTIC_HARP,
                durationSec = 1200
            )
        ),
        Track(
            id = "t_velvet_horizon",
            title = "Velvet Horizon",
            artist = "Nyx Echo",
            mood = MoodCategory.NIGHT,
            moodTagTh = "ค่ำคืน • เปียโนอบอุ่น 24 นาที",
            descriptionTh = "เปียโนบรรยากาศลุ่มลึกสำหรับนั่งคิดงานเงียบ ๆ",
            coverRes = R.drawable.img_hero_stage,
            durationSec = 1440,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = 52,
                chordProgression = listOf(
                    listOf(0, 3, 7, 10),
                    listOf(5, 8, 12, 15),
                    listOf(7, 10, 14, 17),
                    listOf(0, 3, 7, 12)
                ),
                bpm = 64,
                voice = SynthVoice.WARM_PIANO_DRONE,
                durationSec = 1440
            )
        )
    )

    val playlists: List<MixPlaylist> = listOf(
        MixPlaylist(
            id = "p_focus_session",
            title = "โฟกัสยาว ๆ",
            subtitleTh = "บีทนิ่ง + พิณช่วยคุมสมาธิ",
            mood = MoodCategory.FOCUS,
            coverRes = R.drawable.img_hero_stage,
            trackIds = listOf("t_deep_flow", "t_quiet_library", "t_code_sprint", "t_midnight_signal")
        ),
        MixPlaylist(
            id = "p_rainy_lofi",
            title = "โลไฟวันฝนพรำ",
            subtitleTh = "อบอุ่น นุ่มนวล ผ่อนคลาย",
            mood = MoodCategory.CHILL,
            coverRes = R.drawable.img_cover_lofi,
            trackIds = listOf("t_rainy_window", "t_coffee_vinyl", "t_starlight_harp", "t_midnight_signal")
        ),
        MixPlaylist(
            id = "p_night_drive",
            title = "ซิ่งรับลมกลางคืน",
            subtitleTh = "ซินธ์เวฟแสงนีออน",
            mood = MoodCategory.ELECTRONIC,
            coverRes = R.drawable.img_cover_synth,
            trackIds = listOf("t_neon_highway", "t_cyber_horizon", "t_after_hours", "t_velvet_horizon")
        ),
        MixPlaylist(
            id = "p_deep_sleep",
            title = "พักผ่อนใต้แสงเหนือ",
            subtitleTh = "แอมเบียนต์ & เปียโนหลับลึก",
            mood = MoodCategory.RELAX,
            coverRes = R.drawable.img_cover_ambient,
            trackIds = listOf("t_aurora_drift", "t_moonlit_piano", "t_pine_lake", "t_velvet_horizon")
        )
    )

    fun findTrack(id: String): Track? = tracks.find { it.id == id }
}
