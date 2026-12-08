import com.jackil.pal3.RefreshRateModePolicy;

public final class ModePolicyTest {
    private static void expect(float[] rates, int target, int expected) {
        int actual = RefreshRateModePolicy.choose(rates, target);
        if (actual != expected) throw new AssertionError("target=" + target + " expected=" + expected + " actual=" + actual);
    }
    public static void main(String[] args) {
        expect(new float[]{60, 90, 120}, 120, 2);
        expect(new float[]{120, 60, 90}, 90, 2);
        expect(new float[]{120, 60, 90}, 60, 1);
        expect(new float[]{120, 60, 90}, 30, 1);
        expect(new float[]{60}, 120, 0);
        expect(new float[]{60, 90}, 120, 1);
        expect(new float[]{0, 0, 120}, 120, 2);
        expect(new float[]{59.94f, 119.88f}, 120, 1);
        expect(new float[]{Float.NaN, -1, Float.POSITIVE_INFINITY, 60}, 60, 3);
        expect(new float[]{90, 120}, 60, 1);
        expect(new float[]{}, 120, -1);
        expect(new float[]{60}, 0, -1);
        System.out.println("12 refresh-rate mode policy checks passed.");
    }
}
