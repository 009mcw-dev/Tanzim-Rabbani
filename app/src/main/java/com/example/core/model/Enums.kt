package com.example.core.model

enum class MemberRole(val bengaliLabel: String) {
    MEMBER("সদস্য"),
    ADMIN("অ্যাডমিন");

    companion object {
        fun fromRaw(raw: String?): MemberRole =
            entries.firstOrNull { it.name == raw } ?: MEMBER
    }
}

enum class ApprovalStatus(val bengaliLabel: String) {
    PENDING("অনুমোদনের অপেক্ষায়"),
    APPROVED("অনুমোদিত"),
    REJECTED("প্রত্যাখ্যাত");

    companion object {
        fun fromRaw(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ReportCategory(val bengaliLabel: String) {
    ACCIDENT("দুর্ঘটনা"),
    BLOOD_NEED("রক্তের প্রয়োজন"),
    FIRE("অগ্নিকাণ্ড"),
    ILLNESS("অসুস্থতা"),
    MISSING_PERSON("নিখোঁজ ব্যক্তি"),
    OTHER("অন্যান্য জরুরি তথ্য");

    companion object {
        fun fromRaw(raw: String?): ReportCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ReportStatus(val bengaliLabel: String) {
    PENDING("অপেক্ষমাণ"),
    IN_REVIEW("পর্যালোচনাধীন"),
    RESOLVED("সমাধান হয়েছে");

    companion object {
        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AlertStatus(val bengaliLabel: String) {
    ACTIVE("সক্রিয় জরুরি"),
    RESOLVED("সমাধান হয়েছে");

    companion object {
        fun fromRaw(raw: String?): AlertStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}
