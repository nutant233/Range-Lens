package io.github.nutant.rangelens;

import com.electronwill.nightconfig.core.CommentedConfig;
import org.junit.Test;

import static org.junit.Assert.*;

public class RadiusConfigTest {

    @Test
    public void worldRadiusDefaultsTo256AndAcceptsSmallerAndLargerLimits() {
        var config = CommentedConfig.inMemory();
        Lens.SERVER_CONFIG.correct(config);
        assertEquals(256, config.getInt("maxRadius"));
        for (int limit : new int[] { 1, 64, 512, 32767 }) {
            config.set("maxRadius", limit);
            assertTrue(Lens.SERVER_CONFIG.isCorrect(config));
        }
        config.set("maxRadius", 0);
        assertFalse(Lens.SERVER_CONFIG.isCorrect(config));
        config.set("maxRadius", 32768);
        assertFalse(Lens.SERVER_CONFIG.isCorrect(config));
    }
}
