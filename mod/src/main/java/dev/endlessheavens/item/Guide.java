package dev.endlessheavens.item;

/** Which page of the guide belongs to which chapter. Shown by GuideScreen. */
public final class Guide {
    /** The pages keep their numbers forever; new ones are added at the end and put into a chapter here. The first of each lends the chapter its picture. */
    public static final int[][] CHAPTERS = {
            {1, 6, 12, 22, 13, 38}, {63, 2, 3, 4, 5, 7, 8, 37}, {9, 14, 55, 56}, {67, 0, 68, 11, 40},
            {26, 69, 70, 71, 27}, {28, 29, 30, 31, 39}, {10, 48, 47, 49}, {21, 19, 20, 58, 23, 24, 32, 72, 57},
            {16, 17, 18, 54, 64, 35, 34}, {66, 42, 43, 44, 45, 46, 41, 25}, {65, 15, 50, 51, 52, 53}, {59, 36, 33, 60, 61, 62}};
    public static final int PAGES = 73;

    private Guide() {}
}
