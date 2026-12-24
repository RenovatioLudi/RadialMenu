package gtnhqol.radialmenu.core.action;

import java.util.ArrayList;
import java.util.List;

/**
 * A saved set of worn gear, and the plan for putting it back on.
 *
 * <p>
 * Stored as one line per piece: the menu slot, the item's id and whatever else tells two of them apart, separated by
 * tabs. Slots are the player inventory menu's: 5 to 8 for head to feet, 45 for the off hand.
 */
public final class GearSet {

    public static final int[] SLOTS = { 5, 6, 7, 8, 45 };

    /** First slot of the main inventory, and one past the off hand. */
    private static final int FIRST_SOURCE = 9;
    private static final int END = 46;

    /** What one stack is, as far as a set cares. An empty slot has no id. */
    public static final class Piece {

        public final String id;
        public final String detail;

        public Piece(String id, String detail) {
            this.id = id == null ? "" : clean(id);
            this.detail = detail == null ? "" : clean(detail);
        }

        boolean exactly(Piece other) {
            return id.equals(other.id) && detail.equals(other.detail);
        }
    }

    public static final Piece NOTHING = new Piece("", "");

    /** Swap what is in {@link #from} with what is in {@link #to}. */
    public static final class Move {

        public final int from;
        public final int to;

        Move(int from, int to) {
            this.from = from;
            this.to = to;
        }
    }

    public static final class Plan {

        public final List<Move> moves = new ArrayList<>();
        public final List<Piece> missing = new ArrayList<>();
    }

    private GearSet() {}

    private static String clean(String text) {
        return text.replace('\t', ' ')
            .replace('\n', ' ')
            .replace('\r', ' ');
    }

    /** @param worn what is in each of {@link #SLOTS}, in that order */
    public static String format(Piece[] worn) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < SLOTS.length; i++) {
            if (worn[i] == null || worn[i].id.isEmpty()) {
                continue;
            }
            if (text.length() > 0) {
                text.append('\n');
            }
            text.append(SLOTS[i])
                .append('\t')
                .append(worn[i].id)
                .append('\t')
                .append(worn[i].detail);
        }
        return text.toString();
    }

    /** @return the saved piece for each of {@link #SLOTS}, {@link #NOTHING} where the set says nothing */
    public static Piece[] parse(String text) {
        Piece[] pieces = { NOTHING, NOTHING, NOTHING, NOTHING, NOTHING };
        if (text == null) {
            return pieces;
        }
        for (String line : text.split("\n")) {
            String[] parts = line.split("\t", 3);
            if (parts.length < 2 || parts[1].isEmpty()) {
                continue;
            }
            for (int i = 0; i < SLOTS.length; i++) {
                if (parts[0].equals(Integer.toString(SLOTS[i]))) {
                    pieces[i] = new Piece(parts[1], parts.length > 2 ? parts[2] : "");
                }
            }
        }
        return pieces;
    }

    public static int count(String text) {
        int count = 0;
        for (Piece piece : parse(text)) {
            if (!piece.id.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Which swaps put the set on. Slots the set does not mention are left as they are.
     *
     * <p>
     * The very piece that was saved is preferred over another of the same kind, whether it is already on or lying in
     * the inventory.
     *
     * @param saved the set, as {@link #parse} returns it
     * @param menu what is in each slot of the inventory menu; not changed
     */
    public static Plan plan(Piece[] saved, Piece[] menu) {
        Piece[] slots = menu.clone();
        boolean[] settled = new boolean[slots.length];
        Plan plan = new Plan();

        for (int i = 0; i < SLOTS.length; i++) {
            if (!saved[i].id.isEmpty() && slots[SLOTS[i]].exactly(saved[i])) {
                settled[SLOTS[i]] = true;
            }
        }

        // Exact pieces first for every slot, so that a lookalike is not spent where another slot needs the real one.
        for (boolean exact : new boolean[] { true, false }) {
            for (int i = 0; i < SLOTS.length; i++) {
                int to = SLOTS[i];
                Piece wanted = saved[i];
                if (wanted.id.isEmpty() || settled[to]) {
                    continue;
                }
                // An earlier swap may have left the right thing here already.
                if (exact ? slots[to].exactly(wanted) : slots[to].id.equals(wanted.id)) {
                    settled[to] = true;
                    continue;
                }
                for (int from = FIRST_SOURCE; from < Math.min(END, slots.length); from++) {
                    Piece there = slots[from];
                    if (from == to || settled[from]
                        || !(exact ? there.exactly(wanted) : there.id.equals(wanted.id))) {
                        continue;
                    }
                    plan.moves.add(new Move(from, to));
                    slots[from] = slots[to];
                    slots[to] = there;
                    settled[to] = true;
                    break;
                }
            }
        }

        for (int i = 0; i < SLOTS.length; i++) {
            if (!saved[i].id.isEmpty() && !settled[SLOTS[i]]) {
                plan.missing.add(saved[i]);
            }
        }
        return plan;
    }
}
