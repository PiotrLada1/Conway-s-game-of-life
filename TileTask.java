package com.example.demo;

import java.io.Serializable;
import java.util.concurrent.Callable;

public class TileTask implements Callable<TileResult>, Serializable {
    private static final long serialVersionUID = 1L;

    private final int xstart, ystart, h, w;
    private final byte[] halo;

    private TileTask(int xstart, int ystart, int h, int w, byte[] halo) {
        this.xstart = xstart;
        this.ystart = ystart;
        this.h = h;
        this.w = w;
        this.halo = halo;
    }

    public static TileTask of(int[][] grid, int xstart, int ystart, int xpx, int ypx) {
        int rows = grid.length, cols = grid[0].length;
        int h = Math.min(xpx, rows - xstart);
        int w = Math.min(ypx, cols - ystart);
        int stride = w + 2;
        byte[] halo = new byte[(h + 2) * stride];
        for (int i = -1; i <= h; i++) {
            int gx = xstart + i;
            if (gx < 0 || gx >= rows) continue;
            for (int j = -1; j <= w; j++) {
                int gy = ystart + j;
                if (gy >= 0 && gy < cols && grid[gx][gy] == 1) {
                    halo[(i + 1) * stride + (j + 1)] = 1;
                }
            }
        }
        return new TileTask(xstart, ystart, h, w, halo);
    }

    @Override
    public TileResult call() {
        int stride = w + 2;
        byte[] out = new byte[h * w];
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                int row = r + 1, col = c + 1;
                int neighbour = 0;
                for (int i = row - 1; i <= row + 1; i++) {
                    for (int j = col - 1; j <= col + 1; j++) {
                        if (!(i == row && j == col) && halo[i * stride + j] == 1) neighbour++;
                    }
                }
                if (halo[row * stride + col] == 1) {          // S45678
                    if (neighbour >= 4 && neighbour <= 8) out[r * w + c] = 1;
                } else {                                      // B3
                    if (neighbour == 3) out[r * w + c] = 1;
                }
            }
        }
        return new TileResult(xstart, ystart, h, w, out);
    }
}
