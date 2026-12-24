package dev.wyseman.autisnauticsrifts;

/** One directed link. Only the original Sky Islands pair may be moved automatically. */
record StackFace(String from, int origin, String to, int destination) {
    enum Action { KEEP, ADD, MOVE, CONFLICT }

    record Existing(String target, double y, double destY) {}

    Action check(Existing existing) {
        if (existing == null) return Action.ADD;
        if (!to.equals(existing.target)) return Action.CONFLICT;
        double y = existing.y;
        double destY = existing.destY;
        if (y == origin && destY == destination) return Action.KEEP;
        boolean up = from.equals("minecraft:overworld") && to.equals("autisnautics:sky_islands");
        boolean down = from.equals("autisnautics:sky_islands") && to.equals("minecraft:overworld");
        if ((up && y == 656 && origin == 800 && destY == destination)
            || (down && destY == 656 && destination == 800 && y == origin)) return Action.MOVE;
        return Action.CONFLICT;
    }
}
