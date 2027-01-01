package honeydusk.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import honeydusk.visuals.ChatArrival;

@Mixin(ChatComponent.class)
abstract class ChatArrivalMixin {
    // the game's own ways in; 1.20.1 lays the lines out again through the private one alone
    @Inject(require = 2, method = {"addMessage(Lnet/minecraft/network/chat/Component;)V",
            "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V"}, at = @At("HEAD"))
    private void honeydusk$taking(CallbackInfo info) { ChatArrival.taking(true); }

    @Inject(require = 2, method = {"addMessage(Lnet/minecraft/network/chat/Component;)V",
            "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V"}, at = @At("RETURN"))
    private void honeydusk$taken(CallbackInfo info) { ChatArrival.taking(false); }

    // where 1.20.1 lays out the lines of a message, as 1.21.1 does in addMessageToDisplayQueue
    @Inject(require = 1, method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",
            at = @At("HEAD"))
    private void honeydusk$arrived(net.minecraft.network.chat.Component text, net.minecraft.network.chat.MessageSignature signature, int addedTime,
                                   net.minecraft.client.GuiMessageTag tag, boolean again, CallbackInfo info) { ChatArrival.arrived(addedTime); }
}
