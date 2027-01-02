package com.copwithai.popcal;

/**
 * Compact 5x7 dot-matrix bitmap glyphs matching Nothing OS typography.
 * Pure Java so it can be verified standalone and rendered cleanly on Android Canvas.
 */
public final class DotFont {
    public static final int ROWS = 7;
    public static final int COLS = 5;

    private DotFont() {}

    public static String[] glyph(char raw) {
        char c = Character.toUpperCase(raw);
        switch (c) {
            case '0': return new String[]{".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."};
            case '1': return new String[]{"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."};
            case '2': return new String[]{".###.", "#...#", "....#", "..##.", ".#...", "#....", "#####"};
            case '3': return new String[]{".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."};
            case '4': return new String[]{"...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."};
            case '5': return new String[]{"#####", "#....", "####.", "....#", "....#", "#...#", ".###."};
            case '6': return new String[]{".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."};
            case '7': return new String[]{"#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."};
            case '8': return new String[]{".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."};
            case '9': return new String[]{".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."};
            case 'A': return new String[]{".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"};
            case 'B': return new String[]{"####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."};
            case 'C': return new String[]{".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."};
            case 'D': return new String[]{"####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."};
            case 'E': return new String[]{"#####", "#....", "#....", "####.", "#....", "#....", "#####"};
            case 'F': return new String[]{"#####", "#....", "#....", "####.", "#....", "#....", "#...."};
            case 'G': return new String[]{".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".###."};
            case 'H': return new String[]{"#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"};
            case 'I': return new String[]{".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."};
            case 'J': return new String[]{"..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."};
            case 'K': return new String[]{"#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"};
            case 'L': return new String[]{"#....", "#....", "#....", "#....", "#....", "#....", "#####"};
            case 'M': return new String[]{"#...#", "##.##", "#.#.#", "#...#", "#...#", "#...#", "#...#"};
            case 'N': return new String[]{"#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"};
            case 'O': return new String[]{".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."};
            case 'P': return new String[]{"####.", "#...#", "#...#", "####.", "#....", "#....", "#...."};
            case 'Q': return new String[]{".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"};
            case 'R': return new String[]{"####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"};
            case 'S': return new String[]{".####", "#....", "#....", ".###.", "....#", "....#", "####."};
            case 'T': return new String[]{"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."};
            case 'U': return new String[]{"#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."};
            case 'V': return new String[]{"#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."};
            case 'W': return new String[]{"#...#", "#...#", "#...#", "#...#", "#.#.#", "##.##", "#...#"};
            case 'X': return new String[]{"#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"};
            case 'Y': return new String[]{"#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."};
            case 'Z': return new String[]{"#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"};
            case ':': return new String[]{".....", "..#..", "..#..", ".....", "..#..", "..#..", "....."};
            case '-': return new String[]{".....", ".....", ".....", ".###.", ".....", ".....", "....."};
            case '+': return new String[]{".....", "..#..", "..#..", "#####", "..#..", "..#..", "....."};
            case '/': return new String[]{"....#", "...#.", "...#.", "..#..", ".#...", ".#...", "#...."};
            case '.': return new String[]{".....", ".....", ".....", ".....", ".....", "..#..", "....."};
            case ' ': return new String[]{".....", ".....", ".....", ".....", ".....", ".....", "....."};
            default:  return new String[]{".....", ".....", ".....", ".....", ".....", ".....", "....."};
        }
    }

    /** Returns total width in grid units (columns + inter-char gaps). */
    public static float measureUnits(String text, float charGapUnits) {
        if (text == null || text.isEmpty()) return 0f;
        int n = text.length();
        float width = 0f;
        for (int i = 0; i < n; i++) {
            char c = text.charAt(i);
            width += (c == ' ') ? 2.5f : COLS;
            if (i < n - 1) width += charGapUnits;
        }
        return width;
    }
}
