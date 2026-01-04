package fill;

public class CheckerboardPattern implements PatternFill {

    private final int color1;
    private final int color2;
    private final int size;

    public CheckerboardPattern(int color1, int color2, int size) {
        this.color1 = color1;
        this.color2 = color2;
        this.size = size;
    }

    @Override
    public int paint(int x, int y) {
        int xBlock = x / size;
        int yBlock = y / size;
        return (xBlock + yBlock) % 2 == 0 ? color1 : color2;
    }
}