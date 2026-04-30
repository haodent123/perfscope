package org.jeecg.modules.loadcalc.algorithm;

import org.jeecg.modules.loadcalc.entity.Cargo;
import org.jeecg.modules.loadcalc.entity.PackingRule;

import java.util.*;

/**
 * Common utilities for 3D packing algorithms.
 * Includes: orientation filtering, collision detection, support checking, corner point management.
 */
public final class PackingUtils {

    private PackingUtils() {}

    // ========== Orientation / Filtering ==========

    public static Map<String, PackingRule> buildRuleMap(List<PackingRule> rules) {
        Map<String, PackingRule> map = new HashMap<>();
        if (rules != null) {
            for (PackingRule r : rules) {
                map.put(r.getCargoId(), r);
            }
        }
        return map;
    }

    public static double getVolume(Cargo cargo) {
        double l = cargo.getLength() != null ? cargo.getLength() : 0;
        double w = cargo.getWidth() != null ? cargo.getWidth() : 0;
        double h = cargo.getHeight() != null ? cargo.getHeight() : 0;
        return l * w * h;
    }

    /**
     * Three-step progressive filter:
     * Step 1: at least one dimension fits container LENGTH
     * Step 2: another dimension fits container WIDTH
     * Step 3: remaining dimension fits container HEIGHT
     */
    public static List<Orientation> progressiveFilter(Cargo cargo, PackingRule rule,
                                                       double cL, double cW, double cH) {
        double l = cargo.getLength() != null ? cargo.getLength() : 0;
        double w = cargo.getWidth() != null ? cargo.getWidth() : 0;
        double h = cargo.getHeight() != null ? cargo.getHeight() : 0;

        if (l <= 0 || w <= 0 || h <= 0) return Collections.emptyList();

        List<double[]> rawOrientations = getAllowedRotations(cargo, rule, l, w, h);
        if (rawOrientations.isEmpty()) return Collections.emptyList();

        List<Orientation> feasible = new ArrayList<>();

        for (double[] orient : rawOrientations) {
            double dx = orient[0], dy = orient[1], dz = orient[2];

            // Step 1: at least one dimension <= container length
            if (dx > cL && dy > cL && dz > cL) continue;

            // Step 2: find another dimension <= container width
            boolean widthOk = false;
            if (dx <= cL) {
                if (dy <= cW || dz <= cW) widthOk = true;
            }
            if (!widthOk && dy <= cL) {
                if (dx <= cW || dz <= cW) widthOk = true;
            }
            if (!widthOk && dz <= cL) {
                if (dx <= cW || dy <= cW) widthOk = true;
            }
            if (!widthOk) continue;

            // Step 3: all dimensions must fit within container
            if (dx <= cL + 0.01 && dy <= cW + 0.01 && dz <= cH + 0.01) {
                feasible.add(new Orientation(
                        Math.min(dx, cL), Math.min(dy, cW), Math.min(dz, cH),
                        orient[3], orient[4], orient[5]));
            }
        }

        return feasible;
    }

    public static List<double[]> getAllowedRotations(Cargo cargo, PackingRule rule,
                                                      double l, double w, double h) {
        List<double[]> orientations = new ArrayList<>();

        if (Boolean.FALSE.equals(cargo.getRotationAllowed())) {
            orientations.add(new double[]{l, w, h, 0, 0, 0});
            return orientations;
        }

        if (rule == null || Boolean.TRUE.equals(rule.getStandard0Allowed())) {
            orientations.add(new double[]{l, w, h, 0, 0, 0});
        }
        if (rule == null || Boolean.TRUE.equals(rule.getStandard90Allowed())) {
            orientations.add(new double[]{w, l, h, 0, 0, 90});
        }
        if (rule != null && Boolean.TRUE.equals(rule.getTurnUp0Allowed())) {
            orientations.add(new double[]{l, h, w, 90, 0, 0});
        }
        if (rule != null && Boolean.TRUE.equals(rule.getTurnUp90Allowed())) {
            orientations.add(new double[]{h, l, w, 90, 0, 90});
        }
        if (rule != null && Boolean.TRUE.equals(rule.getTurnSide0Allowed())) {
            orientations.add(new double[]{h, w, l, 0, 90, 0});
        }
        if (rule != null && Boolean.TRUE.equals(rule.getTurnSide90Allowed())) {
            orientations.add(new double[]{w, h, l, 0, 90, 90});
        }

        if (orientations.isEmpty()) {
            orientations.add(new double[]{l, w, h, 0, 0, 0});
        }

        return orientations;
    }

    // ========== Collision / Constraints ==========

    public static boolean overlapsAny(double x, double y, double z,
                                       double dx, double dy, double dz,
                                       List<PlacedBox> boxes) {
        for (PlacedBox box : boxes) {
            if (x < box.x + box.dx && x + dx > box.x &&
                y < box.y + box.dy && y + dy > box.y &&
                z < box.z + box.dz && z + dz > box.z) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if a box at (x,y,z) with footprint (dx,dy) is sufficiently supported.
     * - z ~= 0: supported by container floor
     * - z > 0: bottom face must intersect top surfaces of boxes at height z
     * Uses 4x4 grid sampling, requires >= 95% coverage.
     */
    public static boolean isSupported(double x, double y, double z,
                                       double dx, double dy,
                                       List<PlacedBox> boxes) {
        if (z < 0.01) return true;

        List<double[]> supports = new ArrayList<>();
        for (PlacedBox box : boxes) {
            if (Math.abs(box.z + box.dz - z) < 0.01) {
                supports.add(new double[]{box.x, box.y, box.x + box.dx, box.y + box.dy});
            }
        }

        if (supports.isEmpty()) return false;

        int gridN = 4;
        int totalPoints = (gridN + 1) * (gridN + 1);
        int coveredPoints = 0;
        for (int i = 0; i <= gridN; i++) {
            for (int j = 0; j <= gridN; j++) {
                double px = x + dx * i / gridN;
                double py = y + dy * j / gridN;
                for (double[] s : supports) {
                    if (px >= s[0] - 0.01 && px <= s[2] + 0.01 &&
                        py >= s[1] - 0.01 && py <= s[3] + 0.01) {
                        coveredPoints++;
                        break;
                    }
                }
            }
        }
        return (double) coveredPoints / totalPoints >= 0.95;
    }

    public static boolean isBlockedByNoOverstack(double x, double y, double z,
                                                  double dx, double dy, double dz,
                                                  List<PlacedBox> boxes) {
        if (z <= 0.01) return false;
        for (PlacedBox box : boxes) {
            if (box.noOverstack && Math.abs(box.z + box.dz - z) < 0.01) {
                if (x < box.x + box.dx && x + dx > box.x &&
                    y < box.y + box.dy && y + dy > box.y) {
                    return true;
                }
            }
        }
        return false;
    }

    // ========== Corner Point Management ==========

    public static void generateCornerPoints(List<CornerPoint> corners,
                                             PlacedBox box,
                                             List<PlacedBox> placedBoxes,
                                             double cL, double cW, double cH) {
        double x = box.x, y = box.y, z = box.z;
        double dx = box.dx, dy = box.dy, dz = box.dz;

        // 1. Own edge corners
        addCornerIfValid(corners, x + dx, y, z, cL, cW, cH);
        addCornerIfValid(corners, x, y + dy, z, cL, cW, cH);
        if (!box.noOverstack) {
            addCornerIfValid(corners, x, y, z + dz, cL, cW, cH);
        }
        addCornerIfValid(corners, x + dx, y + dy, z, cL, cW, cH);
        if (!box.noOverstack) {
            addCornerIfValid(corners, x + dx, y, z + dz, cL, cW, cH);
            addCornerIfValid(corners, x, y + dy, z + dz, cL, cW, cH);
            addCornerIfValid(corners, x + dx, y + dy, z + dz, cL, cW, cH);
        }

        // 2. Crossing corners with existing boxes
        for (PlacedBox other : placedBoxes) {
            if (other == box) continue;

            if (Math.abs(z - (other.z + other.dz)) < 0.01) {
                if (x + dx > other.x && x < other.x + other.dx) {
                    addCornerIfValid(corners, x + dx, other.y, z, cL, cW, cH);
                    addCornerIfValid(corners, x + dx, other.y + other.dy, z, cL, cW, cH);
                }
                if (y + dy > other.y && y < other.y + other.dy) {
                    addCornerIfValid(corners, other.x, y + dy, z, cL, cW, cH);
                    addCornerIfValid(corners, other.x + other.dx, y + dy, z, cL, cW, cH);
                }
                if (x >= other.x && x + dx <= other.x + other.dx &&
                    y >= other.y && y + dy <= other.y + other.dy) {
                    addCornerIfValid(corners, x + dx, y + dy, z, cL, cW, cH);
                }
            }

            if (Math.abs(x - (other.x + other.dx)) < 0.01) {
                if (z + dz > other.z && z < other.z + other.dz) {
                    if (!box.noOverstack) {
                        addCornerIfValid(corners, x, other.y, z + dz, cL, cW, cH);
                        addCornerIfValid(corners, x, other.y + other.dy, z + dz, cL, cW, cH);
                    }
                }
                if (z < other.z + other.dz) {
                    addCornerIfValid(corners, x, other.y, other.z + other.dz, cL, cW, cH);
                    addCornerIfValid(corners, x, other.y + other.dy, other.z + other.dz, cL, cW, cH);
                }
            }

            if (Math.abs(y - (other.y + other.dy)) < 0.01) {
                if (z + dz > other.z && z < other.z + other.dz) {
                    if (!box.noOverstack) {
                        addCornerIfValid(corners, other.x, y, z + dz, cL, cW, cH);
                        addCornerIfValid(corners, other.x + other.dx, y, z + dz, cL, cW, cH);
                    }
                }
                if (z < other.z + other.dz) {
                    addCornerIfValid(corners, other.x, y, other.z + other.dz, cL, cW, cH);
                    addCornerIfValid(corners, other.x + other.dx, y, other.z + other.dz, cL, cW, cH);
                }
            }
        }
    }

    public static void addCornerIfValid(List<CornerPoint> corners, double x, double y, double z,
                                         double cL, double cW, double cH) {
        if (x <= cL + 0.01 && y <= cW + 0.01 && z <= cH + 0.01 &&
            x >= 0 && y >= 0 && z >= 0) {
            corners.add(new CornerPoint(x, y, z));
        }
    }

    public static void pruneCornerPoints(List<CornerPoint> corners,
                                          List<PlacedBox> boxes,
                                          double cL, double cW, double cH) {
        corners.removeIf(cp -> {
            for (PlacedBox box : boxes) {
                if (cp.x > box.x - 0.01 && cp.x < box.x + box.dx - 0.01 &&
                    cp.y > box.y - 0.01 && cp.y < box.y + box.dy - 0.01 &&
                    cp.z > box.z - 0.01 && cp.z < box.z + box.dz - 0.01) {
                    return true;
                }
            }
            return cp.x > cL || cp.y > cW || cp.z > cH;
        });

        corners.sort(Comparator.comparingDouble((CornerPoint cp) -> cp.z)
                .thenComparingDouble(cp -> cp.y)
                .thenComparingDouble(cp -> cp.x));

        List<CornerPoint> unique = new ArrayList<>();
        for (CornerPoint cp : corners) {
            boolean tooClose = false;
            for (CornerPoint u : unique) {
                if (Math.abs(cp.x - u.x) < 2.0 &&
                    Math.abs(cp.y - u.y) < 2.0 &&
                    Math.abs(cp.z - u.z) < 2.0) {
                    tooClose = true;
                    break;
                }
            }
            if (!tooClose) {
                unique.add(cp);
            }
        }

        corners.clear();
        corners.addAll(unique);
    }

    // ========== Data Classes ==========

    public static class Orientation {
        public final double dx, dy, dz;
        public final double rotX, rotY, rotZ;

        public Orientation(double dx, double dy, double dz, double rotX, double rotY, double rotZ) {
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.rotX = rotX; this.rotY = rotY; this.rotZ = rotZ;
        }
    }

    public static class CornerPoint {
        public final double x, y, z;

        public CornerPoint(double x, double y, double z) {
            this.x = x; this.y = y; this.z = z;
        }
    }

    public static class PlacedBox {
        public final double x, y, z;
        public final double dx, dy, dz;
        public final boolean noOverstack;

        public PlacedBox(double x, double y, double z, double dx, double dy, double dz, boolean noOverstack) {
            this.x = x; this.y = y; this.z = z;
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.noOverstack = noOverstack;
        }
    }
}
