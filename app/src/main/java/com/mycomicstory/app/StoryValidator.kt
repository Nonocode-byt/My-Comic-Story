package com.mycomicstory.app

data class StoryValidationIssue(
    val severity: Severity,
    val category: String,
    val message: String,
    val suggestion: String = ""
) {
    enum class Severity(val label: String) {
        BLOCKER("يحتاج إصلاح"),
        WARNING("ملاحظة"),
        INFO("معلومة")
    }
}

data class StoryValidationReport(
    val issues: List<StoryValidationIssue>,
    val wordCount: Int
) {
    val blockerCount: Int
        get() = issues.count { it.severity == StoryValidationIssue.Severity.BLOCKER }
    val warningCount: Int
        get() = issues.count { it.severity == StoryValidationIssue.Severity.WARNING }
}

object StoryValidator {
    fun validate(
        title: String,
        manuscript: String,
        chapters: List<StoryChapter>,
        characters: List<StoryCharacter>
    ): StoryValidationReport {
        val issues = mutableListOf<StoryValidationIssue>()
        val chapterText = chapters.joinToString("\n\n") { it.content }
        val allText = listOf(manuscript, chapterText)
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
        val wordCount = Regex("[A-Za-z]+(?:['’-][A-Za-z]+)*")
            .findAll(allText).count()

        if (title.isBlank()) {
            issues += issue(StoryValidationIssue.Severity.BLOCKER, "العنوان",
                "عنوان القصة غير موجود.", "أضف عنوانًا باللغة الإنجليزية.")
        }
        if (allText.isBlank()) {
            issues += issue(StoryValidationIssue.Severity.BLOCKER, "المحتوى",
                "لا يوجد نص قصة لمراجعته.", "أضف النص الرئيسي أو محتوى فصل واحد على الأقل.")
        }
        chapters.forEachIndexed { index, chapter ->
            if (chapter.title.isBlank()) {
                issues += issue(StoryValidationIssue.Severity.WARNING, "الفصول",
                    "الفصل " + (index + 1) + " من غير عنوان.", "أضف عنوانًا واضحًا باللغة الإنجليزية.")
            }
            if (chapter.content.isBlank()) {
                issues += issue(StoryValidationIssue.Severity.BLOCKER, "الفصول",
                    "الفصل " + (index + 1) + " فارغ.", "اكتب محتوى الفصل أو احذفه.")
            }
        }

        val paragraphs = allText.split(Regex("\n\\s*\n+"))
            .map { it.trim().lowercase().replace(Regex("\\s+"), " ") }
            .filter { it.length >= 40 }
        val repeatedParagraphs = paragraphs.groupingBy { it }.eachCount().filterValues { it > 1 }
        if (repeatedParagraphs.isNotEmpty()) {
            val count = repeatedParagraphs.values.sumOf { it - 1 }
            issues += issue(StoryValidationIssue.Severity.WARNING, "التكرار",
                "تم العثور على " + count + " فقرة مكررة حرفيًا.", "راجع الفقرات؛ قد يكون التكرار مقصودًا أحيانًا.")
        }

        val sentences = Regex("[^.!?]+[.!?]").findAll(allText)
            .map { it.value.trim().lowercase().replace(Regex("[^a-z0-9 ]"), "").replace(Regex("\\s+"), " ") }
            .filter { it.length >= 24 }
            .toList()
        val repeatedSentences = sentences.groupingBy { it }.eachCount().filterValues { it > 1 }
        if (repeatedSentences.isNotEmpty()) {
            val count = repeatedSentences.values.sumOf { it - 1 }
            issues += issue(StoryValidationIssue.Severity.WARNING, "التكرار",
                "فيه " + count + " جملة متكررة.", "راجع إن كان التكرار مقصودًا أم ناتجًا عن النسخ.")
        }

        if (Regex(" {2,}").containsMatchIn(allText)) {
            issues += issue(StoryValidationIssue.Severity.WARNING, "التنسيق",
                "فيه مسافات متتالية داخل النص.", "استخدم مسافة واحدة بين الكلمات.")
        }
        if (Regex("\\s+[,.!?;:]").containsMatchIn(allText)) {
            issues += issue(StoryValidationIssue.Severity.WARNING, "علامات الترقيم",
                "فيه مسافة قبل علامة ترقيم.", "احذف المسافة قبل علامة الترقيم.")
        }
        if (Regex("[,.!?;:][A-Za-z]").containsMatchIn(allText)) {
            issues += issue(StoryValidationIssue.Severity.WARNING, "علامات الترقيم",
                "قد تكون فيه مسافة ناقصة بعد علامة ترقيم.", "راجع المسافات بعد علامات الترقيم.")
        }

        val commonErrors = listOf(
            Regex("\\b(alot)\\b", RegexOption.IGNORE_CASE) to "كلمة alot غالبًا تُكتب a lot.",
            Regex("\\b(could|would|should|might|must) of\\b", RegexOption.IGNORE_CASE) to
                "راجع تعبير could/would/should of؛ غالبًا المقصود have.",
            Regex("\\b(your) welcome\\b", RegexOption.IGNORE_CASE) to
                "راجع your welcome؛ قد يكون المقصود you're welcome."
        )
        commonErrors.forEach { (pattern, message) ->
            if (pattern.containsMatchIn(allText)) {
                issues += issue(StoryValidationIssue.Severity.WARNING, "مراجعة لغوية",
                    message, "راجع الجملة في سياقها قبل تعديلها.")
            }
        }

        characters.filter { it.name.isNotBlank() }.forEach { character ->
            val namePattern = Regex(
                "(?<![A-Za-z])" + Regex.escape(character.name.trim()) + "(?![A-Za-z])",
                RegexOption.IGNORE_CASE
            )
            if (allText.isNotBlank() && !namePattern.containsMatchIn(allText)) {
                issues += issue(StoryValidationIssue.Severity.WARNING, "الشخصيات",
                    "الشخصية المسجلة '" + character.name + "' لم يظهر اسمها في النص.",
                    "تأكد هل الشخصية لازم تظهر في هذا الجزء.")
            }
        }

        issues += issue(StoryValidationIssue.Severity.INFO, "الأصالة",
            "الفحص المحلي لا يثبت الأصالة عالميًا ولا يكشف كل أوجه التشابه مع الكتب المنشورة.",
            "يلزم فحص تشابه موثوق ومراجعة بشرية؛ هذا الفحص لا يرفع نصك لأي خدمة خارجية.")
        issues += issue(StoryValidationIssue.Severity.INFO, "المراجعة الأدبية",
            "منطق الحبكة ودوافع الشخصيات والإيقاع والابتكار تحتاج مراجعة أدبية كاملة.",
            "راجع تسلسل الأحداث وثبات الشخصيات قبل اعتماد النسخة النهائية.")
        if (wordCount > 0) {
            issues += issue(StoryValidationIssue.Severity.INFO, "حجم النص",
                "عدد الكلمات المكتشفة: " + wordCount + ".", "قارنه بالطول المستهدف والفئة العمرية.")
        }

        return StoryValidationReport(issues, wordCount)
    }


    /**
     * Local heuristic checks for one chapter and its neighboring context.
     * This does not assess semantic plot logic or prove originality.
     */
    fun validateChapter(
        chapterIndex: Int,
        chapter: StoryChapter,
        previousChapters: List<StoryChapter>,
        nextChapters: List<StoryChapter>
    ): StoryValidationReport {
        val issues = mutableListOf<StoryValidationIssue>()
        val text = chapter.content
        val wordCount = Regex("[A-Za-z]+(?:['’-][A-Za-z]+)*").findAll(text).count()

        if (chapter.title.isBlank()) {
            issues += issue(StoryValidationIssue.Severity.WARNING, "عنوان الفصل",
                "الفصل ${chapterIndex + 1} من غير عنوان.", "أضف عنوانًا واضحًا باللغة الإنجليزية.")
        }
        if (text.isBlank()) {
            issues += issue(StoryValidationIssue.Severity.BLOCKER, "محتوى الفصل",
                "الفصل فارغ.", "اكتب مسودة الفصل قبل الانتقال للفصل التالي.")
        }

        val paragraphs = text.split(Regex("\\n\\s*\\n+"))
            .map { it.trim().lowercase().replace(Regex("\\s+"), " ") }
            .filter { it.length >= 40 }
        if (paragraphs.groupingBy { it }.eachCount().any { it.value > 1 }) {
            issues += issue(StoryValidationIssue.Severity.WARNING, "تكرار داخل الفصل",
                "فيه فقرات مكررة داخل الفصل.", "راجع الفقرات المتكررة واحذف النسخ غير المقصودة.")
        }

        val previousParagraphs = previousChapters.flatMap { prior ->
            prior.content.split(Regex("\\n\\s*\\n+"))
                .map { it.trim().lowercase().replace(Regex("\\s+"), " ") }
                .filter { it.length >= 40 }
        }.toSet()
        if (paragraphs.any { it in previousParagraphs }) {
            issues += issue(StoryValidationIssue.Severity.WARNING, "التكرار بين الفصول",
                "فيه فقرة مطابقة لفقرة في فصل سابق.", "تأكد إن إعادة الفقرة مقصودة وليست تكرارًا بالخطأ.")
        }

        val sentences = Regex("[^.!?]+[.!?]").findAll(text)
            .map { it.value.trim().lowercase().replace(Regex("[^a-z0-9 ]"), "").replace(Regex("\\s+"), " ") }
            .filter { it.length >= 24 }
            .toList()
        if (sentences.groupingBy { it }.eachCount().any { it.value > 1 }) {
            issues += issue(StoryValidationIssue.Severity.WARNING, "الجمل المتكررة",
                "تم العثور على جمل متكررة داخل الفصل.", "راجع التكرار وتأكد إنه مقصود.")
        }

        if (Regex("\\b(TODO|TBD|PLACEHOLDER|INSERT HERE)\\b|\\[[^]]{1,40}\\]", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            issues += issue(StoryValidationIssue.Severity.WARNING, "عناصر غير مكتملة",
                "قد يحتوي الفصل على Placeholder أو ملاحظة مؤقتة.", "استبدل الملاحظات المؤقتة بنص نهائي.")
        }
        if (text.startsWith("OUTLINE — not finished prose.")) {
            issues += issue(StoryValidationIssue.Severity.BLOCKER, "المسودة",
                "المحتوى ما زال مخططًا مبدئيًا وليس فصلًا مكتوبًا.", "اكتب المسودة الكاملة للفصل قبل اعتماده.")
        }
        if (Regex(" {2,}|\\s+[,.!?;:]|[,.!?;:][A-Za-z]").containsMatchIn(text)) {
            issues += issue(StoryValidationIssue.Severity.WARNING, "التنسيق",
                "راجع المسافات وعلامات الترقيم في الفصل.", "استخدم مسافة واحدة، ولا تضع مسافة قبل علامة الترقيم.")
        }

        issues += issue(StoryValidationIssue.Severity.INFO, "نطاق الفحص",
            "الفحص محلي ويكشف أنماطًا نصية واضحة فقط؛ لا يحكم على منطق الحبكة أو جودة الأدب بشكل كامل.",
            "راجع اتصال الأحداث ودوافع الشخصيات يدويًا.")
        issues += issue(StoryValidationIssue.Severity.INFO, "الفصول التالية",
            if (nextChapters.isEmpty()) "ده آخر فصل في المخطط الحالي." else "عدد الفصول التالية في المخطط: ${nextChapters.size}.",
            "تأكد إن نهاية الفصل تمهّد منطقيًا لما بعده دون حرق أحداث غير لازمة.")
        if (wordCount > 0) {
            issues += issue(StoryValidationIssue.Severity.INFO, "حجم الفصل",
                "عدد الكلمات في الفصل: $wordCount.", "قارنه بإيقاع القصة والطول المستهدف.")
        }
        return StoryValidationReport(issues, wordCount)
    }

    private fun issue(
        severity: StoryValidationIssue.Severity,
        category: String,
        message: String,
        suggestion: String = ""
    ) = StoryValidationIssue(severity, category, message, suggestion)
}
