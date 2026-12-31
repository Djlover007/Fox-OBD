package de.foxobd.lizenz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoxKeyTest {
    @Test
    fun gleicheSchluesselWieFoxLizenz() {
        val d = FoxKey.derive("Ein langer Satz als Passwort 7")
        val pub = FoxKey.pub(d)
        val dev = FoxKey.device("abc")
        assertEquals("FOXPA773ZEF_HeauhOrQTFWLRD1psJAwYWr1ZKJ1mWc3_yjt", pub)
        assertEquals("TRDV-D2SQ-3CTU", dev)
        // von der JavaScript-Fassung erstellt
        val js = "FOXLPfhDvnho0xLmEktmFTuqa-Nre0JNDMeZHRKUb8TSNaNkorIoK2eh3k1TkkGBkTSBL0FCiP-b27j78W2xBapPyg"
        assertTrue(FoxKey.verify(pub, "obd", dev, js))
        assertTrue(FoxKey.verify(pub, "obd", dev, FoxKey.sign(d, "obd", dev)))
        assertFalse(FoxKey.verify(pub, "wetter", dev, js))
    }
}
