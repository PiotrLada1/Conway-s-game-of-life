package com.example.demo;

import java.io.Serializable;

public class TileResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int xstart, ystart, h, w;
    private final byte[] cells;

    public TileResult(int xstart, int ystart, int h, int w, byte[] cells) {
        this.xstart = xstart;
        this.ystart = ystart;
        this.h = h;
        this.w = w;
        this.cells = cells;
    }

    public void applyTo(int[][] dest) {
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                dest[xstart + r][ystart + c] = cells[r * w + c];
            }
        }
    }
}
