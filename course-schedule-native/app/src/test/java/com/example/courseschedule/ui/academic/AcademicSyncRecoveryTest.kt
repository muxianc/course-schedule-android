package com.example.courseschedule.ui.academic

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class AcademicSyncRecoveryTest {
    @Test fun expiredSessionIsNotASuccessfulSync() {
        val raw = """[{"name":"课表","status":200,"login":true,"rows":[]},{"name":"读取超时","status":0,"rows":[]}]"""
        assertEquals(0, successfulAcademicPages(raw).length())
    }

    @Test fun failedPagesKeepCachedScheduleAndExams() {
        val cached = """[{"name":"课表","status":200,"rows":[["旧课表"]]},{"name":"考试安排","status":200,"rows":[["旧考试"]]}]"""
        val failed = """[{"name":"课表","status":503,"rows":[]},{"name":"考试安排","status":200,"login":true,"rows":[]}]"""
        val result = JSONArray(mergeLatestAcademicSnapshot(cached, failed))
        assertEquals(2, result.length())
        assertEquals("旧课表", result.getJSONObject(0).getJSONArray("rows").getJSONArray(0).getString(0))
        assertEquals("旧考试", result.getJSONObject(1).getJSONArray("rows").getJSONArray(0).getString(0))
    }

    @Test fun unrelatedSuccessPageDoesNotOverwriteExamsOrGrades() {
        val raw = """[
            {"name":"考试安排","status":200,"dataVerified":false,"rows":[["状态","未查询到记录"]]},
            {"name":"成绩","status":200,"dataVerified":false,"rows":[["状态","未查询到记录"]]}
        ]"""
        assertEquals(0, successfulAcademicPages(raw).length())
    }

    @Test fun successfulEmptyExamsReplaceOldExams() {
        val cached = """[{"name":"考试安排","status":200,"rows":[["旧考试"]]}]"""
        val fresh = """[{"name":"考试安排","status":200,"login":false,"rows":[]}]"""
        val result = JSONArray(mergeLatestAcademicSnapshot(cached, fresh))
        assertEquals(0, result.getJSONObject(0).getJSONArray("rows").length())
    }

    @Test fun credentialsOnlyGoToExactHttpsSchoolOrigin() {
        assertTrue(isTrustedAcademicUrl("https://jw.cdut.edu.cn/jsxsd/"))
        assertTrue(isTrustedAcademicUrl("https://cas.paas.cdut.edu.cn/cas/login"))
        assertFalse(isTrustedAcademicUrl("https://jw.cdut.edu.cn.evil.com/jsxsd/"))
        assertFalse(isTrustedAcademicUrl("https://evil.com/jw.cdut.edu.cn/jsxsd/"))
        assertFalse(isTrustedAcademicUrl("http://jw.cdut.edu.cn/"))
        assertFalse(isTrustedAcademicUrl("https://jw.cdut.edu.cn:8443/"))
    }
}
