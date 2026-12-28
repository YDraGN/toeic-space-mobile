package com.toeicspace.android.feature.grammar.domain

/*
 * Khung chương trình "Ngữ pháp TOEIC 0 → 990", the same as the web (grammar-curriculum.ts): five
 * stages and 44 topics numbered across stages. The roadmap is drawn from it, so it opens offline;
 * the topic content (theory, words, questions) comes from the Content service.
 */

data class CurriculumTopic(
    val number: Int,
    val title: String,
    /** Marked as a key topic on the web roadmap. */
    val featured: Boolean = false,
) {
    /** The API key, "04". */
    val key: String get() = topicKey(number)
}

data class CurriculumStage(
    /** "01".."05", the API key. */
    val number: String,
    /** TOEIC score the stage aims at, "250+". */
    val score: String,
    val title: String,
    val description: String,
    val testTitle: String,
    val testDescription: String,
    val topics: List<CurriculumTopic>,
) {
    /** 1-based position on the roadmap. */
    val order: Int get() = number.toInt()
}

/** Two-digit API key of a topic number: 4 → "04". */
fun topicKey(number: Int): String = number.toString().padStart(2, '0')

object GrammarCurriculum {
    val stages: List<CurriculumStage> =
        listOf(
            CurriculumStage(
                number = "01",
                score = "250+",
                title = "Khởi động",
                description = "Mất gốc → Có nền",
                testTitle = "Checkpoint 250+",
                testDescription = "Tổng ôn Chặng 01",
                topics =
                    listOf(
                        CurriculumTopic(1, "Cấu trúc câu tiếng Anh căn bản"),
                        CurriculumTopic(2, "Động từ chính, trợ động từ & TO BE"),
                        CurriculumTopic(3, "Câu khẳng định, phủ định & nghi vấn"),
                        CurriculumTopic(4, "Danh từ căn bản"),
                        CurriculumTopic(5, "Mạo từ & từ chỉ định"),
                        CurriculumTopic(6, "Đại từ & sở hữu"),
                        CurriculumTopic(7, "Tính từ & trạng từ căn bản"),
                        CurriculumTopic(8, "Các thì tiếng Anh nền tảng"),
                        CurriculumTopic(9, "Giới từ & liên từ căn bản"),
                    ),
            ),
            CurriculumStage(
                number = "02",
                score = "450+",
                title = "Phản xạ",
                description = "Biết quy tắc → Nhận diện nhanh",
                testTitle = "Checkpoint 450+",
                testDescription = "Tổng ôn Chặng 02",
                topics =
                    listOf(
                        CurriculumTopic(10, "Word Form căn bản"),
                        CurriculumTopic(11, "Danh từ & cụm danh từ"),
                        CurriculumTopic(12, "Từ hạn định & lượng từ"),
                        CurriculumTopic(13, "Tính từ & trạng từ trong TOEIC"),
                        CurriculumTopic(14, "Hệ thống thì & dấu hiệu thời gian"),
                        CurriculumTopic(15, "Hòa hợp Chủ ngữ – Động từ"),
                        CurriculumTopic(16, "Câu bị động"),
                        CurriculumTopic(17, "Gerund, Infinitive & Verb Pattern"),
                        CurriculumTopic(18, "Giới từ đi cùng từ"),
                        CurriculumTopic(19, "So sánh & mức độ"),
                    ),
            ),
            CurriculumStage(
                number = "03",
                score = "650+",
                title = "Tăng tốc",
                description = "Phân tích cấu trúc → Xử lý câu phức",
                testTitle = "Grammar Test 650+",
                testDescription = "Kiểm tra Chặng 03",
                topics =
                    listOf(
                        CurriculumTopic(20, "Liên từ, giới từ & quan hệ logic"),
                        CurriculumTopic(21, "Mệnh đề quan hệ"),
                        CurriculumTopic(22, "Mệnh đề trạng ngữ"),
                        CurriculumTopic(23, "Mệnh đề danh từ"),
                        CurriculumTopic(24, "Câu điều kiện"),
                        CurriculumTopic(25, "Phân từ hiện tại & quá khứ"),
                        CurriculumTopic(26, "Mệnh đề rút gọn"),
                        CurriculumTopic(27, "Cụm danh từ phức & hệ thống bổ nghĩa"),
                        CurriculumTopic(28, "Word Form Mastery"),
                        CurriculumTopic(29, "Phân tích cấu trúc câu TOEIC", featured = true),
                    ),
            ),
            CurriculumStage(
                number = "04",
                score = "800+",
                title = "Bứt phá",
                description = "Làm chủ câu dài & cấu trúc khó",
                testTitle = "Grammar Challenge 800+",
                testDescription = "Thử thách Chặng 04",
                topics =
                    listOf(
                        CurriculumTopic(30, "Hệ thống thì nâng cao"),
                        CurriculumTopic(31, "Bị động nâng cao & cấu trúc tường thuật"),
                        CurriculumTopic(32, "Verb Pattern & Causative nâng cao"),
                        CurriculumTopic(33, "Quan hệ từ nâng cao"),
                        CurriculumTopic(34, "Modal nâng cao & suy đoán"),
                        CurriculumTopic(35, "Cấu trúc giả định"),
                        CurriculumTopic(36, "Cấu trúc song song & liên từ tương liên"),
                        CurriculumTopic(37, "Phân tích câu nhiều tầng bổ nghĩa"),
                    ),
            ),
            CurriculumStage(
                number = "05",
                score = "990",
                title = "Về đích",
                description = "Độ chính xác, tốc độ & khả năng làm chủ ngữ cảnh",
                testTitle = "Grammar Mastery Test 990",
                testDescription = "100 câu",
                topics =
                    listOf(
                        CurriculumTopic(38, "Vị trí từ bổ nghĩa & nghĩa của câu"),
                        CurriculumTopic(39, "Danh hóa & cụm danh từ mật độ cao"),
                        CurriculumTopic(40, "Cấu trúc nâng cao mở rộng"),
                        CurriculumTopic(41, "Grammar Mastery trong Part 6"),
                        CurriculumTopic(42, "Grammar Mastery trong Part 7"),
                        CurriculumTopic(43, "Phân biệt các lựa chọn gần nhau", featured = true),
                        CurriculumTopic(44, "Grammar Speed & Error Clinic"),
                    ),
            ),
        )

    val topicCount: Int = stages.sumOf { it.topics.size }

    fun stage(number: String): CurriculumStage? = stages.firstOrNull { it.number == number }

    fun stageOfTopic(topic: Int): CurriculumStage? =
        stages.firstOrNull { stage -> stage.topics.any { it.number == topic } }

    fun topic(number: Int): CurriculumTopic? =
        stageOfTopic(number)?.topics?.firstOrNull { it.number == number }
}
