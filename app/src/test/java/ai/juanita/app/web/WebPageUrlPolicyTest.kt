package ai.juanita.app.web

import org.junit.Assert.assertThrows
import org.junit.Test

class WebPageUrlPolicyTest {
    @Test
    fun rejectsNonHttpsSchemes() {
        assertThrows(IllegalArgumentException::class.java) {
            WebPageUrlPolicy.validate("http://example.com/article")
        }
    }

    @Test
    fun rejectsEmbeddedCredentials() {
        assertThrows(IllegalArgumentException::class.java) {
            WebPageUrlPolicy.validate("https://user:pass@example.com/")
        }
    }

    @Test
    fun rejectsLocalhostBeforeNetworkAccess() {
        assertThrows(IllegalArgumentException::class.java) {
            WebPageUrlPolicy.validate("https://localhost/")
        }
    }

    @Test
    fun rejectsPrivateIpv4Literal() {
        assertThrows(IllegalArgumentException::class.java) {
            WebPageUrlPolicy.validate("https://127.0.0.1/")
        }
    }

    @Test
    fun rejectsNonstandardPorts() {
        assertThrows(IllegalArgumentException::class.java) {
            WebPageUrlPolicy.validate("https://example.com:8443/")
        }
    }

    @Test
    fun requiresAnAbsoluteUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            WebPageUrlPolicy.validate("/relative/path")
        }
    }
}
