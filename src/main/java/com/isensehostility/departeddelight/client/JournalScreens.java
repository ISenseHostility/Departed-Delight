package com.isensehostility.departeddelight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

import java.util.List;

/** Shows the journal in the familiar book screen. Only ever called on the client. */
public final class JournalScreens {
    private JournalScreens() {
    }

    public static void open(List<Component> pages) {
        //? if >=26.3 {
        /*Minecraft.getInstance().gui.setScreen(new BookViewScreen(new BookViewScreen.BookAccess(pages)));
        *///?} elif >=1.21 {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(pages)));
        //?} else {
        /*Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess() {
            @Override
            public int getPageCount() {
                return pages.size();
            }

            @Override
            public FormattedText getPageRaw(int page) {
                return pages.get(page);
            }
        }));
        *///?}
    }
}
