import com.oneportal.common.PortalBox;
import com.oneportal.common.PortalMath;
import java.util.List;

public final class MathCheck {
    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    static PortalBox portal(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        return new PortalBox(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static void main(String[] args) {
        // Overworld -> Nether. Two 2-wide portals, centres 1 and 257 (the classic 257-block span).
        PortalMath.SolveResult ow = PortalMath.solve(
            List.of(portal(0, 64, 0, 1, 66, 0), portal(256, 64, 0, 257, 66, 0)),
            0.125, true, -64, 319);
        check(ow.feasible(), "257-block overworld span should fit");
        check(ow.scaledSpanX() == 32, "scaled span should be 32, got " + ow.scaledSpanX());
        check(ow.rangeMinX() == 16 && ow.rangeMaxX() == 16, "target X should be 16, got " + ow.rangeMinX() + ".." + ow.rangeMaxX());
        check(ow.targetX() == 16, "recommended X");
        check(ow.targetY() == 64, "recommended Y from bottom Y=64, got " + ow.targetY());
        check(!ow.yClamped(), "normal Y must not be clamped");
        check(ow.radius() == 16, "nether radius");

        // One block too far: centres 1 and 265 -> scaled 0 and 33.
        PortalMath.SolveResult tooFar = PortalMath.solve(
            List.of(portal(0, 64, 0, 1, 66, 0), portal(264, 64, 0, 265, 66, 0)),
            0.125, true, -64, 319);
        check(!tooFar.feasible(), "33-block scaled span must not fit");
        check(tooFar.allowedSpan() == 32, "allowed span");

        // Nether -> Overworld. Two 2-wide portals; every block is an entry, so the scaled
        // footprint of each portal is 16 blocks wide (not a point).
        PortalMath.SolveResult nether = PortalMath.solve(
            List.of(portal(0, 64, 0, 1, 66, 1), portal(0, 64, 30, 1, 66, 31)),
            8.0, false, -64, 319);
        check(nether.feasible(), "nether 30-block span with 2-wide portals should fit");
        check(nether.scaledSpanZ() == 248, "scaled span 248, got " + nether.scaledSpanZ());
        check(nether.radius() == 128, "overworld radius");
        check(nether.targetZ() == 128, "target Z 128, got " + nether.targetZ());

        // The extra portal width consumes the margin: a 32-block offset no longer fits.
        PortalMath.SolveResult netherTooFar = PortalMath.solve(
            List.of(portal(0, 64, 0, 1, 66, 1), portal(0, 64, 32, 1, 66, 33)),
            8.0, false, -64, 319);
        check(!netherTooFar.feasible(), "32-block offset with 2-wide portals must not fit");

        // 33-wide Nether portal: block centres span exactly 256 blocks (not 264 block edges),
        // so it still fits in one 256-wide search square.
        PortalMath.SolveResult wide = PortalMath.solve(
            List.of(portal(0, 64, 0, 32, 66, 32)),
            8.0, false, -64, 319);
        check(wide.feasible(), "33x33 Nether portal should fit");
        check(wide.scaledSpanX() == 256 && wide.scaledSpanZ() == 256, "33x33 scaled span 256, got " + wide.scaledSpanX() + "x" + wide.scaledSpanZ());
        check(wide.targetX() == 132 && wide.targetZ() == 132, "33x33 target 132,132, got " + wide.targetX() + "," + wide.targetZ());

        // The user's case: a 257 x 257 plane where every block is a portal block. The scaled
        // footprint is 32 x 32, so exactly one target block can cover every entry point.
        PortalMath.SolveResult giant = PortalMath.solve(
            List.of(portal(-262, 64, 90, -6, 66, 346)),
            0.125, true, -64, 319);
        check(giant.feasible(), "257x257 portal plane should fit at a single point");
        check(giant.scaledSpanX() == 32 && giant.scaledSpanZ() == 32, "giant scaled span 32x32");
        check(giant.rangeMinX() == -17 && giant.rangeMaxX() == -17, "giant target X -17");
        check(giant.rangeMinZ() == 27 && giant.rangeMaxZ() == 27, "giant target Z 27");
        check(giant.targetX() == -17 && giant.targetZ() == 27, "giant recommendation");

        // Y is only a suggestion and gets clamped into the destination build height.
        PortalMath.SolveResult high = PortalMath.solve(
            List.of(portal(0, 300, 0, 1, 302, 1)), 0.125, true, 0, 255);
        check(high.feasible(), "single portal");
        check(high.targetY() == 252, "nether Y clamp, got " + high.targetY());
        check(high.yClamped(), "out-of-range Y must report clamped");

        // Three portals: the mean of the scaled centres is used.
        PortalMath.SolveResult three = PortalMath.solve(
            List.of(portal(8, 10, 0, 9, 12, 1), portal(80, 10, 8, 81, 12, 9), portal(160, 10, 16, 161, 12, 17)),
            0.125, true, -64, 319);
        check(three.feasible(), "three portals");
        check(three.targetX() == 10, "mean X 10, got " + three.targetX());
        check(three.targetZ() == 1, "mean Z 1, got " + three.targetZ());

        boolean threw = false;
        try {
            PortalMath.solve(List.of(), 0.125, true, 0, 255);
        } catch (IllegalArgumentException expected) {
            threw = true;
        }
        check(threw, "empty list must throw");

        System.out.println("MathCheck: all assertions passed");
        System.out.println("  overworld 257 span -> " + ow.targetX() + ", " + ow.targetY() + ", " + ow.targetZ());
        System.out.println("  nether 30 span    -> " + nether.targetX() + ", " + nether.targetY() + ", " + nether.targetZ());
        System.out.println("  33x33 nether      -> " + wide.targetX() + ", " + wide.targetY() + ", " + wide.targetZ());
        System.out.println("  giant 257 plane   -> " + giant.targetX() + ", " + giant.targetY() + ", " + giant.targetZ() + " range X[" + giant.rangeMinX() + ".." + giant.rangeMaxX() + "] Z[" + giant.rangeMinZ() + ".." + giant.rangeMaxZ() + "]");
    }
}
