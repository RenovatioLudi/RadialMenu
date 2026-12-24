package gtnhqol.radialmenu.core.action;

/**
 * The actions this port adds, which the original does not have. They sit in one type of their own, so everything that
 * came from the original behaves as it did and a profile without them is one the original could read.
 */
public final class ExtraActions {

    public static final String EXTRA = "extra";

    public static final String PARAM_KIND = "kind";
    public static final String PARAM_TEXT = "text";
    public static final String PARAM_DRAFT = "draft";
    public static final String PARAM_SCREEN = "screen";
    public static final String PARAM_ITEM = "item";
    public static final String PARAM_GEAR = "gear";

    public static final String CLIPBOARD = "clipboard";
    public static final String CHAT_DRAFT = "chatDraft";
    public static final String OPEN_SCREEN = "openScreen";
    public static final String USE_ITEM = "useItem";
    public static final String EQUIP_SET = "equipSet";

    private ExtraActions() {}

    public static void register() {
        ActionTypes.register(
            new ActionType(
                EXTRA,
                "radialmenu.action.extra",
                false,
                ActionField.enumeration(
                    PARAM_KIND,
                    "radialmenu.action.extra.kind",
                    CLIPBOARD,
                    CLIPBOARD,
                    CHAT_DRAFT,
                    OPEN_SCREEN,
                    USE_ITEM,
                    EQUIP_SET),
                ActionField.multiline(PARAM_TEXT, "radialmenu.action.extra.text", ""),
                ActionField.string(PARAM_DRAFT, "radialmenu.action.extra.draft", ""),
                // Only screens with no keybinding of their own: the inventory, advancements and the rest are
                // already reachable through the keybind action.
                ActionField.enumeration(
                    PARAM_SCREEN,
                    "radialmenu.action.extra.screen",
                    "options",
                    "options",
                    "video",
                    "sounds",
                    "controls",
                    "keybinds",
                    "statistics"),
                ActionField.item(PARAM_ITEM, "radialmenu.action.extra.item"),
                ActionField.gear(PARAM_GEAR, "radialmenu.action.extra.gear")));
    }

    /** Whether a field of the extra type belongs to the chosen kind. Any other field always does. */
    public static boolean isRelevant(ActionSpec spec, ActionField field) {
        if (spec == null || !EXTRA.equals(spec.type) || PARAM_KIND.equals(field.key)) {
            return true;
        }
        String kind = spec.getString(PARAM_KIND, CLIPBOARD);
        switch (field.key) {
            case PARAM_TEXT:
                return CLIPBOARD.equals(kind);
            case PARAM_DRAFT:
                return CHAT_DRAFT.equals(kind);
            case PARAM_SCREEN:
                return OPEN_SCREEN.equals(kind);
            case PARAM_ITEM:
                return USE_ITEM.equals(kind);
            case PARAM_GEAR:
                return EQUIP_SET.equals(kind);
            default:
                return true;
        }
    }
}
