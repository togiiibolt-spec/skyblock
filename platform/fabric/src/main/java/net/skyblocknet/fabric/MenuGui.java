package net.skyblocknet.fabric;
import net.minecraft.world.entity.player.Inventory; import net.minecraft.world.entity.player.Player; import net.minecraft.world.inventory.*;
import net.minecraft.world.SimpleContainer; import net.minecraft.world.item.ItemStack;
import net.skyblocknet.common.platform.PlatformAdapter.*;
/**
 * Server-side chest GUI. EVERY click is cancelled (we never call super.clicked), so players can't move, take or dupe menu items.
 * [VERIFY on 26.1] ChestMenu constructor and clicked(int,int,ClickType,Player) signature.
 */
final class MenuGui extends ChestMenu {
    private final MenuView view;
    MenuGui(int id, Inventory inv, SimpleContainer c, MenuView view) { super(MenuType.GENERIC_9x6, id, inv, c, 6); this.view = view; }
    @Override public void clicked(int slot, int button, ClickType type, Player player) {
        if (slot < 0 || slot >= 54) return;                       // ignore clicks outside the chest area
        Slot s = view.slots().get(slot);
        if (s != null) s.onClick().accept(player.getUUID());
    }
    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }   // shift-click disabled
    @Override public boolean stillValid(Player player) { return true; }
}
