package dev.wyseman.autisnauticsrifts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Decides which bosses leave a rift room. Free of Minecraft types so it can be unit tested. */
final class BossRoomOccupancy {
    private BossRoomOccupancy() {}

    /**
     * @param members       living bosses of one type in the room, including {@code newcomer}
     * @param isPartner     true for extra bosses spawned by the old prestige code
     * @param dropPartners  true if partners must go (sealed room); the oldest partner still stays when
     *                      the room has no other boss, because the room cannot be opened without one
     * @param cap           how many bosses may remain
     * @param newcomerStays true if an altar summoned the newcomer, so the oldest others leave instead
     */
    static <T> List<T> surplus(
        List<T> members, T newcomer, Predicate<T> isPartner, ToIntFunction<T> age,
        boolean dropPartners, int cap, boolean newcomerStays
    ) {
        List<T> leaving = new ArrayList<>();
        List<T> staying = new ArrayList<>(members);
        if (dropPartners) {
            List<T> partners = new ArrayList<>(members.stream().filter(isPartner).toList());
            if (partners.size() == members.size()) {
                partners.stream().max(Comparator.comparingInt(age)).ifPresent(partners::remove);
            }
            leaving.addAll(partners);
            staying.removeAll(partners);
        }

        int excess = staying.size() - Math.max(1, cap);
        if (excess <= 0 || !staying.contains(newcomer)) {
            return leaving;
        }
        if (newcomerStays) {
            staying.stream()
                .filter(m -> m != newcomer)
                .sorted(Comparator.comparingInt(age).reversed())
                .limit(excess)
                .forEach(leaving::add);
        } else {
            leaving.add(newcomer);
        }
        return leaving;
    }
}
