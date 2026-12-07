package unicode.sinhala.keyboard

import org.junit.Assert.*
import org.junit.Test

class FoxCodePointDeletionTest {
    @Test fun asciiAndSinhala() {
        assertEquals(1, FoxCodePointDeletion.utf16UnitsBefore("abc", 1))
        assertEquals(2, FoxCodePointDeletion.utf16UnitsBefore("සි", 2))
    }
    @Test fun supplementaryCodePoint() {
        assertEquals(2, FoxCodePointDeletion.utf16UnitsBefore("a😀", 1))
        assertEquals(3, FoxCodePointDeletion.utf16UnitsBefore("a😀", 2))
    }
    @Test fun malformedOrInsufficientSuffix() {
        assertNull(FoxCodePointDeletion.utf16UnitsBefore("\uDE00", 1))
        assertNull(FoxCodePointDeletion.utf16UnitsBefore("\uD83D", 1))
        assertNull(FoxCodePointDeletion.utf16UnitsBefore("a", 2))
        assertNull(FoxCodePointDeletion.utf16UnitsBefore("", 1))
        assertNull(FoxCodePointDeletion.utf16UnitsBefore("a", -1))
        assertEquals(0, FoxCodePointDeletion.utf16UnitsBefore("", 0))
    }
    @Test fun exactSuffixPreservesSurrogatePair() {
        assertEquals("😀", FoxCodePointDeletion.suffix("a😀", 1))
        assertEquals("ක්", FoxCodePointDeletion.suffix("අක්", 2))
        assertNull(FoxCodePointDeletion.suffix("a", 2))
    }
}
