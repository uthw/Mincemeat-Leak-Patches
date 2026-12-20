package dev.leakpatches;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Zero-stream replacement for {@code Rat.aiStep}'s pack update. Selects the closest 4 matching rats
 * in a single O(n) pass with no {@code Stream}, {@code Comparator.comparing}, or {@code Double} boxing.
 */
public final class CavernsRatHelper {
    private static final int MAX_PACK = 4;

    private CavernsRatHelper() {}

    public static <T extends Entity> List<T> selectClosestPack(
            Entity self, Level level, Class<T> type, AABB box, Predicate<? super T> filter, List<T> cached) {
        if (cached != null && (self.tickCount + self.getId()) % 20 != 0) {
            return cached;
        }
        List<T> found = level.getEntitiesOfClass(type, box, filter);
        int size = found.size();
        if (size <= 1) {
            return found;
        }
        int keep = Math.min(size, MAX_PACK);
        ArrayList<T> best = new ArrayList<>(keep);
        double[] bestDist = new double[keep];
        for (int i = 0; i < size; i++) {
            T candidate = found.get(i);
            double d = self.distanceToSqr(candidate);
            int n = best.size();
            if (n < keep) {
                int pos = n;
                while (pos > 0 && d < bestDist[pos - 1]) {
                    pos--;
                }
                best.add(pos, candidate);
                if (pos < n) {
                    System.arraycopy(bestDist, pos, bestDist, pos + 1, n - pos);
                }
                bestDist[pos] = d;
            } else if (d < bestDist[keep - 1]) {
                int pos = keep - 1;
                while (pos > 0 && d < bestDist[pos - 1]) {
                    pos--;
                }
                for (int j = keep - 1; j > pos; j--) {
                    best.set(j, best.get(j - 1));
                    bestDist[j] = bestDist[j - 1];
                }
                best.set(pos, candidate);
                bestDist[pos] = d;
            }
        }
        return best;
    }
}
