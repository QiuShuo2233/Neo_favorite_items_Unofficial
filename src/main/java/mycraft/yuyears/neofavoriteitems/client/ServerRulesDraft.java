package mycraft.yuyears.neofavoriteitems.client;

import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig;
import mycraft.yuyears.neofavoriteitems.ServerRulesSnapshot;

final class ServerRulesDraft {
    boolean autoUnlockEmptySlots;
    boolean lockEmptySlots;
    boolean allowItemsIntoLockedEmptySlots;
    boolean preventClick;
    boolean preventDrop;
    boolean preventQuickMove;
    boolean preventShiftClick;
    boolean preventDrag;
    boolean preventSwap;
    boolean allowBypassWithKey;
    NeoFavoriteItemsConfig.SlotMoveBehavior moveBehavior;
    boolean preserveLockedSlotContents;
    boolean debugEnabled;

    static ServerRulesDraft from(ServerRulesSnapshot source) {
        ServerRulesDraft draft = new ServerRulesDraft();
        draft.autoUnlockEmptySlots = source.autoUnlockEmptySlots();
        draft.lockEmptySlots = source.lockEmptySlots();
        draft.allowItemsIntoLockedEmptySlots = source.allowItemsIntoLockedEmptySlots();
        draft.preventClick = source.preventClick();
        draft.preventDrop = source.preventDrop();
        draft.preventQuickMove = source.preventQuickMove();
        draft.preventShiftClick = source.preventShiftClick();
        draft.preventDrag = source.preventDrag();
        draft.preventSwap = source.preventSwap();
        draft.allowBypassWithKey = source.allowBypassWithKey();
        draft.moveBehavior = source.moveBehavior();
        draft.preserveLockedSlotContents = source.preserveLockedSlotContents();
        draft.debugEnabled = source.debugEnabled();
        return draft;
    }

    ServerRulesSnapshot toSnapshot() {
        return new ServerRulesSnapshot(
            autoUnlockEmptySlots, lockEmptySlots, allowItemsIntoLockedEmptySlots,
            preventClick, preventDrop, preventQuickMove, preventShiftClick,
            preventDrag, preventSwap, allowBypassWithKey, moveBehavior,
            preserveLockedSlotContents, debugEnabled
        );
    }
}
