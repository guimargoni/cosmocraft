package com.cosmocraft.armor;

import java.util.List;

/**
 * A constellation drawing: stars in normalized coordinates (0..1, y pointing down) and the lines between them.
 * Used by the HUD portrait, the roulette screen and the sky effects of the techniques.
 */
public record Constellation(List<float[]> stars, List<int[]> lines) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final List<float[]> stars = new java.util.ArrayList<>();
        private final List<int[]> lines = new java.util.ArrayList<>();

        public Builder star(float x, float y) {
            stars.add(new float[] {x, y});
            return this;
        }

        /** Connects the given star indexes in sequence. */
        public Builder path(int... indexes) {
            for (int i = 0; i + 1 < indexes.length; i++) {
                lines.add(new int[] {indexes[i], indexes[i + 1]});
            }
            return this;
        }

        public Constellation build() {
            return new Constellation(List.copyOf(stars), List.copyOf(lines));
        }
    }
}
