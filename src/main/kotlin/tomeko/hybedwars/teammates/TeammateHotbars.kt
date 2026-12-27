package tomeko.hybedwars.teammates

//? if 1.8.9 {
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Gui
import net.minecraft.client.gui.ScaledResolution
import net.minecraft.client.renderer.GlStateManager
import net.minecraft.client.renderer.RenderHelper
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.nbt.NBTTagList
import tomeko.hybedwars.compmc.TeamMessage
import tomeko.hybedwars.config.HyBedWarsConfig
import tomeko.hybedwars.location.LocationPackets

object TeammateHotbars {
    private const val SLOT = 18
    private const val ROW = 29
    private const val WIDTH = SLOT * 9
    private const val BACKGROUND = 0x60000000
    private const val SELECTED = 0x80FFFFFF.toInt()

    private var lastData: TeamMessage? = null
    private var rows: List<Pair<TeamMessage.Hotbar, List<ItemStack?>>> = emptyList()

    private fun stack(slot: TeamMessage.Slot?): ItemStack? {
        if (slot == null) return null
        val item = Item.getByNameOrId(slot.id) ?: return null
        val stack = ItemStack(item, slot.count, slot.damage)
        if (slot.enchanted) stack.setTagInfo("ench", NBTTagList())
        return stack
    }

    fun render() {
        if (!HyBedWarsConfig.enabled || !HyBedWarsConfig.teammateHotbars) return
        val mc = Minecraft.getMinecraft()
        if (mc.gameSettings.showDebugInfo) return
        val data = LocationPackets.compMCData ?: return
        val hotbars = data.hotbars ?: return
        if (hotbars.isEmpty()) return

        if (data !== lastData) {
            lastData = data
            rows = hotbars.map { hotbar -> hotbar to hotbar.slots.map { stack(it) } }
        }

        val scale = HyBedWarsConfig.teammateHotbarsSize / 100f
        val screen = ScaledResolution(mc)
        val x = (screen.scaledWidth - WIDTH * scale) * HyBedWarsConfig.teammateHotbarsX / 100f
        val y = (screen.scaledHeight - ROW * rows.size * scale) * HyBedWarsConfig.teammateHotbarsY / 100f
        val font = mc.fontRendererObj

        GlStateManager.pushMatrix()
        GlStateManager.translate(x, y, 0f)
        GlStateManager.scale(scale, scale, 1f)
        GlStateManager.enableBlend()

        for ([index, row] in rows.withIndex()) {
            val [hotbar, stacks] = row
            val top = index * ROW
            font.drawStringWithShadow(hotbar.name, 0f, top.toFloat(), 0xFFFFFF)
            val slotTop = top + 10
            Gui.drawRect(0, slotTop, WIDTH, slotTop + SLOT, BACKGROUND)
            val held = hotbar.held.coerceIn(0, 8) * SLOT
            Gui.drawRect(held, slotTop, held + SLOT, slotTop + SLOT, SELECTED)

            GlStateManager.color(1f, 1f, 1f, 1f)
            GlStateManager.enableRescaleNormal()
            GlStateManager.enableDepth()
            RenderHelper.enableGUIStandardItemLighting()
            for ([slot, stack] in stacks.withIndex()) {
                if (stack == null) continue
                mc.renderItem.renderItemAndEffectIntoGUI(stack, slot * SLOT + 1, slotTop + 1)
                mc.renderItem.renderItemOverlayIntoGUI(font, stack, slot * SLOT + 1, slotTop + 1, null)
            }
            RenderHelper.disableStandardItemLighting()
            GlStateManager.disableRescaleNormal()
            GlStateManager.disableDepth()
            GlStateManager.enableBlend()
        }

        GlStateManager.popMatrix()
        GlStateManager.color(1f, 1f, 1f, 1f)
    }
}
//?}
