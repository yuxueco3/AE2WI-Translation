package io.github.ae2wichinese.data;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import static org.junit.Assert.*;

public class TranslationScopeTest {
    @Test
    public void nestedFailureRestoresScopeAndOtherThreadsRemainUntouched() throws Exception {
        assertNull(TranslationScope.lookup("name"));
        try (TranslationScope outer = new TranslationScope(Collections.singletonMap("name", "outer"))) {
            AtomicReference<String> other = new AtomicReference<>();
            Thread thread = new Thread(() -> other.set(TranslationScope.lookup("name")));
            thread.start();
            thread.join();
            assertNull(other.get());
            try {
                try (TranslationScope inner = new TranslationScope(Collections.singletonMap("name", "inner"))) {
                    assertEquals("inner", TranslationScope.lookup("name"));
                    throw new IllegalStateException("test");
                }
            } catch (IllegalStateException expected) {
                assertEquals("test", expected.getMessage());
            }
            assertEquals("outer", TranslationScope.lookup("name"));
        }
        assertNull(TranslationScope.lookup("name"));
    }
}
