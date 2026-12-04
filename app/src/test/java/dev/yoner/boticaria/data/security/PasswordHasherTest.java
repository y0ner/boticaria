package dev.yoner.boticaria.data.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

/** Pruebas unitarias en JVM para PBKDF2-HMAC-SHA256 y PasswordHasher. */
public class PasswordHasherTest {

    @Test
    public void pbkdf2CumpleVectorRfc7914PasswdSaltUnaIteracion() {
        byte[] derived = PasswordHasher.pbkdf2(
                "passwd".getBytes(StandardCharsets.UTF_8),
                "salt".getBytes(StandardCharsets.UTF_8),
                1,
                64
        );
        assertEquals(
                "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc"
                        + "49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783",
                PasswordHasher.toHex(derived)
        );
    }

    @Test
    public void pbkdf2CumpleVectorRfc7914PasswordNaCl80000Iteraciones() {
        byte[] derived = PasswordHasher.pbkdf2(
                "Password".getBytes(StandardCharsets.UTF_8),
                "NaCl".getBytes(StandardCharsets.UTF_8),
                80_000,
                64
        );
        assertEquals(
                "4ddcd8f60b98be21830cee5ef22701f9641a4418d04c0414aeff08876b34ab56"
                        + "a1d425a1225833549adb841b51c9b3176a272bdebba1d078478f62b397f33c8d",
                PasswordHasher.toHex(derived)
        );
    }

    @Test
    public void pbkdf2CumpleVectorDemo1234Con1000Iteraciones() {
        byte[] salt = PasswordHasher.fromHex("000102030405060708090a0b0c0d0e0f");
        byte[] derived = PasswordHasher.pbkdf2(
                "demo1234".getBytes(StandardCharsets.UTF_8),
                salt,
                1000,
                32
        );
        assertEquals(
                "7d0ed2cbeb44619e7269fe6b84b8dfaee7e2edc1dd3caf18a065fdf601b4c285",
                PasswordHasher.toHex(derived)
        );
    }

    @Test
    public void hashCumpleFormatoYGeneraSalesDistintas() {
        PasswordHasher hasher = new PasswordHasher(1000);
        String hash1 = hasher.hash("demo1234");
        String hash2 = hasher.hash("demo1234");

        assertTrue(hash1.matches("^pbkdf2-sha256\\$1000\\$[0-9a-f]{32}\\$[0-9a-f]{64}$"));
        assertTrue(hash2.matches("^pbkdf2-sha256\\$1000\\$[0-9a-f]{32}\\$[0-9a-f]{64}$"));
        assertNotEquals(hash1, hash2);
    }

    @Test
    public void verifyAciertaConClaveCorrectaYFallaConOtra() {
        PasswordHasher hasher = new PasswordHasher(1000);
        String stored = hasher.hash("demo1234");

        assertTrue(hasher.verify("demo1234", stored));
        assertFalse(hasher.verify("claveIncorrecta", stored));
    }

    @Test
    public void verifyUsaIteracionesGuardadasEnElHash() {
        String stored = new PasswordHasher(1000).hash("demo1234");
        PasswordHasher fastHasher = new PasswordHasher(5);

        assertTrue(fastHasher.verify("demo1234", stored));
    }

    @Test
    public void verifyDevuelveFalseAnteEntradasMalFormadasONulos() {
        PasswordHasher hasher = new PasswordHasher(1000);
        String valid = hasher.hash("demo1234");
        String salt32 = "000102030405060708090a0b0c0d0e0f";
        String hash64 = "7d0ed2cbeb44619e7269fe6b84b8dfaee7e2edc1dd3caf18a065fdf601b4c285";

        assertFalse(hasher.verify(null, valid));
        assertFalse(hasher.verify("demo1234", null));
        assertFalse(hasher.verify("demo1234", ""));
        assertFalse(hasher.verify("", valid));
        assertFalse(hasher.verify("demo1234", "sha256$1000$" + salt32 + "$" + hash64));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$abc$" + salt32 + "$" + hash64));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$0$" + salt32 + "$" + hash64));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$-10$" + salt32 + "$" + hash64));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$+1000$" + salt32 + "$" + hash64));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$1000$" + salt32.substring(0, 30) + "$" + hash64));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$1000$" + salt32 + "$" + hash64.substring(0, 62)));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$1000$" + salt32 + "00$" + hash64));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$1000$" + salt32 + "$" + hash64 + "00"));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$1000$" + salt32 + "$abc"));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$1000$" + salt32 + "$zzzz" + hash64.substring(4)));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$1000$" + salt32));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$1000$" + salt32 + "$" + hash64 + "$extra"));
        assertFalse(hasher.verify("demo1234", "pbkdf2-sha256$1000$" + salt32 + "$"));
    }

    @Test
    public void hashYVerifyConClaveVaciaNoLanzanExcepcion() {
        PasswordHasher hasher = new PasswordHasher(50);
        String stored = hasher.hash("");

        assertTrue(hasher.verify("", stored));
        assertFalse(hasher.verify("no-vacia", stored));
    }

    @Test
    public void constructorRechazaIteracionesNoPositivas() {
        try {
            new PasswordHasher(0);
            fail("Debió lanzar IllegalArgumentException con 0 iteraciones");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage() != null && !expected.getMessage().isEmpty());
        }
    }
}
