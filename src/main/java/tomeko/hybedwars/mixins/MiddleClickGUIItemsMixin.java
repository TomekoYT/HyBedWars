package tomeko.hybedwars.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if 1.8.9 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.Slot;
//?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >= 26.4 {
/^import net.minecraft.client.gui.components.inventory.SlotWidget;
 ^///?} else {
//? if >= 26.3 {
/^import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
^///?}
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tomeko.hybedwars.config.HyBedWarsConfig;
import tomeko.hybedwars.location.LocationPackets;

import java.util.List;

//? if 1.8.9 {
@Mixin(GuiContainer.class)
 //?} else {
/*@Mixin(AbstractContainerScreen.class)
*///?}
abstract class MiddleClickGUIItemsMixin {
    @WrapOperation(
            method = "mouseClicked",
            at = @At(
                    value = "INVOKE",
                    target =
                            //? if 1.8.9 {
                            "Lnet/minecraft/client/gui/inventory/GuiContainer;handleMouseClick(Lnet/minecraft/inventory/Slot;III)V"
                             //?} elif >= 26.4 {
                            /*"Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;tryPickUpItem(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IIZZ)V"
                             *///?} elif >= 26.3 {
                            /*"Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;slotClicked(Lnet/minecraft/world/inventory/Slot;ILnet/minecraft/client/input/MouseButtonEvent;Lnet/minecraft/world/inventory/ContainerInput;)V"
                    *///?}
            )
    )
    private void hybedwars$useMiddleClick(
            //? if >= 26.4 {
            /*AbstractContainerScreen instance,
            SlotWidget slotWidget,
            int slotId,
            int button,
            boolean cloning,
            boolean hasShiftDown,
            Operation<Void> original
            *///?} else {
            //? if 1.8.9
            GuiContainer instance,
            //? else
            //AbstractContainerScreen instance,
            Slot slot,
            int slotId,
            //? if >= 26.3
            //MouseButtonEvent event,
            //? else
            int clickedButton,
            //? if 1.8.9
            int clickType,
            //? else
            //ContainerInput clickType,
            Operation<Void> original
            //?}
    ) {
        //? if >= 26.4 {
        /*if (hybedwars$shouldCallOriginal(instance, slotWidget, slotId, button, cloning, hasShiftDown)) {
            original.call(instance, slotWidget, slotId, button, cloning, hasShiftDown);
            return;
        }

        original.call(instance, slotWidget, slotId, 2, true, false);
        *///?} else {
        //? if >= 26.3 {
        /*int clickedButton = switch (event.button()) {
            case 1 -> 0;
            case 3 -> 1;
            default -> event.button();
        };
        *///?}

        if (hybedwars$shouldCallOriginal(instance, slot, clickedButton, clickType)) {
            original.call(
                    instance,
                    slot,
                    slotId,
                    //? if >= 26.3 {
                    /*event,
                    *///?} else {
                    clickedButton,
                     //?}
                    clickType
            );
            return;
        }

        original.call(
                instance,
                slot,
                slotId,
                //? if >= 26.3 {
                /*new MouseButtonEvent(event.x(), event.y(), new MouseButtonInfo(2, event.modifiers())),
                *///?} else {
                2,
                 //?}
                //? if 1.8.9 {
                3
                 //?} elif >= 26.1 {
                /*ContainerInput.CLONE
                *///?}
        );
        //?}
    }


    private static boolean hybedwars$shouldCallOriginal(
            //? if >= 26.4 {
            /*AbstractContainerScreen instance,
            SlotWidget slotWidget,
            int slotId,
            int button,
            boolean cloning,
            boolean hasShiftDown
            *///?} else {
            //? if 1.8.9 {
            GuiContainer instance,
             //?} else {
            /*AbstractContainerScreen instance,
            *///?}
            Slot slot,
            int clickedButton,
            //? if 1.8.9 {
            int clickType
             //?} else {
            /*ContainerInput clickType
            *///?}
            //?}
    ) {
        //? if >= 26.4 {
        /*boolean isPickup = !cloning && slotId != -999 && !hasShiftDown;

        if (
                button != 0
                        || !isPickup
                        || !(instance.getMenu() instanceof ChestMenu)
                        || !LocationPackets.INSTANCE.getOnHypixel()
                        || slotWidget == null
        ) return true;
        *///?} else {
        if (
                clickedButton != 0
                        //? if 1.8.9 {
                        || clickType != 0
                         //?} else {
                        /*|| clickType != ContainerInput.PICKUP
                        *///?}
                        //? if 1.8.9 {
                        || !(instance instanceof GuiChest)
                         //?} else {
                        /*|| !(instance.getMenu() instanceof ChestMenu)
                        *///?}
                        || !LocationPackets.INSTANCE.getOnHypixel()
                        || slot == null
            //? if 1.8.9 {
                        || !slot.getHasStack()
                        || !(instance.inventorySlots instanceof ContainerChest)
                        //?}
        ) return true;
        //?}

        //? if 1.8.9 {
        List<String> tooltip = slot.getStack().getTooltip(Minecraft.getMinecraft().thePlayer, Minecraft.getMinecraft().gameSettings.advancedItemTooltips);
         //?} elif >= 26.4 {
        /*List<Component> tooltip = slotWidget.slot().getItem().getTooltipLines(Item.TooltipContext.EMPTY, Minecraft.getInstance().player, TooltipFlag.NORMAL);
         *///?} else {
        /*List<Component> tooltip = slot.getItem().getTooltipLines(Item.TooltipContext.EMPTY, Minecraft.getInstance().player, TooltipFlag.NORMAL);
        *///?}
        for (
            //? if 1.8.9 {
            String line
             //?} else {
                /*Component line
            *///?}
                : tooltip
        ) {
            if (hybedwars$moreThanOneButton(
                    line
                            //? if fabric {
                            /*.getString()
                    *///?}
            )) return true;
        }

        String containerTitle =
                //? if 1.8.9 {
                ((ContainerChest) instance.inventorySlots).getLowerChestInventory().getDisplayName().getUnformattedText();
                 //?} else {
                /*instance.getTitle().getString();
        *///?}

        return !HyBedWarsConfig.INSTANCE.getMiddleClickInBedwarsShop()
                || !LocationPackets.INSTANCE.getInBedwars()
                || (!containerTitle.equals("Quick Buy")
                && !containerTitle.equals("Blocks")
                && !containerTitle.equals("Melee")
                && !containerTitle.equals("Armor")
                && !containerTitle.equals("Tools")
                && !containerTitle.equals("Ranged")
                && !containerTitle.equals("Potions")
                && !containerTitle.equals("Utility")
                && !containerTitle.equals("Rotating Items")
                && !containerTitle.equals("Upgrades & Traps"));
    }

    private static boolean hybedwars$moreThanOneButton(String text) {
        text = text.toLowerCase();

        // Fireball's "Right-click to launch!" describes using the item after buying it, not an extra action on the slot
        if (text.contains("right-click to launch")) return false;

        return text.contains("right-click")
                || text.contains("right click")
                || text.contains("left-click")
                || text.contains("left click");
    }
}