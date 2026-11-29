package com.example.courseschedule.ui.academic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AcademicBackgroundPageTest {
    @Test
    fun classifiesTheSchoolRedirectsSeparatelyFromThePortal() {
        assertEquals(AcademicBackgroundPage.PORTAL, academicBackgroundPage("https://jw.cdut.edu.cn/jsxsd/"))
        assertEquals(
            AcademicBackgroundPage.SIGN_IN,
            academicBackgroundPage("https://jw.cdut.edu.cn/sso/login.jsp")
        )
        assertEquals(
            AcademicBackgroundPage.SIGN_IN,
            academicBackgroundPage("https://jw.cdut.edu.cn/Logon.do")
        )
        assertEquals(
            AcademicBackgroundPage.SIGN_IN,
            academicBackgroundPage("https://cas.paas.cdut.edu.cn/cas/login?service=https%3A%2F%2Fjw.cdut.edu.cn")
        )
        assertEquals(
            AcademicBackgroundPage.PORTAL,
            academicBackgroundPage("https://jw.cdut.edu.cn/jsxsd/framework/xsMainV.jsp;jsessionid=example")
        )
        assertEquals(
            AcademicBackgroundPage.SIGN_IN,
            academicBackgroundPage("https://jw.cdut.edu.cn/jsxsd/xk/LoginToXk;jsessionid=example")
        )
    }

    @Test
    fun keepsTheSchoolCallbackOnHttps() {
        assertEquals(
            "https://jw.cdut.edu.cn/sso/login.jsp?ticket=example%2Bvalue",
            academicBackgroundHttpsUpgrade("http://jw.cdut.edu.cn/sso/login.jsp?ticket=example%2Bvalue")
        )
        assertNull(academicBackgroundHttpsUpgrade("http://jw.cdut.edu.cn.example.invalid/sso/login.jsp"))
        assertNull(academicBackgroundHttpsUpgrade("http://jw.cdut.edu.cn/sso/logout.jsp"))
        assertNull(academicBackgroundHttpsUpgrade("http://cas.paas.cdut.edu.cn/cas/login"))
    }

    @Test
    fun blocksNonSchoolUrlsNonStandardPortsAndLogout() {
        val blocked = listOf(
            "http://jw.cdut.edu.cn/jsxsd/",
            "https://jw.cdut.edu.cn:8443/jsxsd/",
            "https://jw.cdut.edu.cn.example.invalid/jsxsd/",
            "https://jw.cdut.edu.cn.example.invalid/Logon.do",
            "https://cas.paas.cdut.edu.cn/cas/logout",
            "https://jw.cdut.edu.cn/sso/logout.jsp",
            "not a URL"
        )
        blocked.forEach { assertEquals(it, AcademicBackgroundPage.BLOCKED, academicBackgroundPage(it)) }
    }
}
