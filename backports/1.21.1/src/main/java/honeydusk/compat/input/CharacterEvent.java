package honeydusk.compat.input;

import net.minecraft.util.StringUtil;

// a letter typed over a menu, as 1.21.9 and later hand it to a screen
public record CharacterEvent(int codepoint, int modifiers) {
    public boolean isAllowedChatCharacter() { return StringUtil.isAllowedChatCharacter((char) codepoint); }

    public String codepointAsString() { return Character.toString(codepoint); }
}
