package net.mcreator.eldervale.client.ui.inventory;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.mcreator.eldervale.inventory.BackpackMenu;
import net.mcreator.eldervale.client.ui.kit.FantasyUi;
import net.mcreator.eldervale.client.ui.kit.EldervaleV2;
import net.mcreator.eldervale.client.ui.kit.UiKit;

public final class InventoryRenderer {
    private InventoryRenderer(){}
    public static void drawWindow(GuiGraphics g,Font f,InventoryLayout l,int color,int used,int total,
                                  String filter,int page,int pages,int matches,boolean filtered,boolean focused) {
        FantasyUi.panel(g,l.x(),l.y(),l.width(),l.height(),color);
        FantasyUi.card(g,l.x()+4,l.y()+3,35,14,FantasyUi.CYAN,false);
        FantasyUi.center(g,f,"Home",l.x()+21,l.y()+6,0.8F,FantasyUi.IVORY);
        FantasyUi.title(g,f,"Inventory",l.x()+l.width()/2,l.y()+6,1.08F);
        UiKit.divider(g,l.x()+5,l.x()+l.width()-5,l.y()+19,FantasyUi.GOLD);
        FantasyUi.inset(g,l.gearX(),l.y()+21,l.gearW(),l.height()-24);
        if(l.gearW()>=60 && l.height()>=165){
            int ax=l.gearX()+(l.gearW()-52)/2,ay=l.y()+130;
            for(int i=0;i<3;i++){FantasyUi.slot(g,ax+i*18,ay,16,false);FantasyUi.gem(g,ax+i*18+8,ay+8,3,FantasyUi.VIOLET);}
            FantasyUi.center(g,f,"Accessories (reserved)",l.gearX()+l.gearW()/2,ay+19,Math.min(0.65F,(l.gearW()-3F)/f.width("Accessories (reserved)")),FantasyUi.MUTED);
        }
        FantasyUi.inset(g,l.gridX(),l.y()+21,l.gridW(),l.height()-24);
        // Entire UI uses our frames; EditBox draws text/caret only (no vanilla background).
        FantasyUi.card(g,l.searchX(),l.searchY(),l.searchW(),16,FantasyUi.CYAN,focused);
        int sx=l.searchX()+7,sy=l.searchY()+6;
        EldervaleV2.outline(g,sx-3,sy-3,6,6,FantasyUi.GOLD);
        g.fill(sx+2,sy+2,sx+5,sy+4,FantasyUi.GOLD);
        FantasyUi.card(g,l.filterX(),l.searchY(),l.filterW(),16,FantasyUi.CYAN,filtered);
        FantasyUi.center(g,f,filter+" v",l.filterX()+l.filterW()/2,l.searchY()+4,0.8F,FantasyUi.IVORY);
        g.drawString(f,filtered?"Found: "+matches:"Backpack",l.mainX(),l.y()+43,FantasyUi.GOLD,false);
        String count=used+"/"+total;g.drawString(f,count,l.gridX()+l.gridW()-6-f.width(count),l.y()+43,FantasyUi.MUTED,false);
        FantasyUi.card(g,l.mainX(),l.navY(),17,14,FantasyUi.CYAN,page>0);
        FantasyUi.center(g,f,"<",l.mainX()+8,l.navY()+3,.85F,page>0?FantasyUi.IVORY:FantasyUi.MUTED);
        FantasyUi.card(g,l.nextX(),l.navY(),17,14,FantasyUi.CYAN,page+1<pages);
        FantasyUi.center(g,f,">",l.nextX()+8,l.navY()+3,.85F,page+1<pages?FantasyUi.IVORY:FantasyUi.MUTED);
        FantasyUi.center(g,f,"Page "+(page+1)+"/"+pages+"  |  Hotbar",l.gridX()+l.gridW()/2,l.navY()+3,.78F,FantasyUi.GOLD);
        if(filtered&&matches==0)FantasyUi.center(g,f,"No matching items",l.gridX()+l.gridW()/2,l.mainY()+7,.8F,FantasyUi.MUTED);
    }
    public static void drawModel(GuiGraphics g,InventoryLayout l,int mx,int my,Player p){
        int x=l.gearX()+25,y=l.y()+26,w=l.gearW()-28,h=Math.min(98,l.height()-45);
        if(w<17)return;
        FantasyUi.inset(g,x,y,w,h);
        FantasyUi.gem(g,x+w/2,y+h-10,Math.min(8,w/4),FantasyUi.VIOLET);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+1,y+1,x+w-1,y+h-8,Math.max(7,Math.min(40,w/2)),0.0625F,(float)mx,(float)my,p);
    }
    public static void drawSlots(GuiGraphics g,InventoryLayout l,List<Slot> slots,Slot hover,ItemStack carried,int hotbar){
        for(Slot s:slots){
            if(!s.isActive())continue;
            int x=l.x()+s.x-1,y=l.y()+s.y-1;
            FantasyUi.slot(g,x,y,18,s==hover);
            if(s.index==BackpackMenu.HOTBAR_START+hotbar)EldervaleV2.outline(g,x,y,18,18,FantasyUi.GOLD);
            if(s==hover&&!carried.isEmpty()&&!s.mayPlace(carried))EldervaleV2.outline(g,x,y,18,18,FantasyUi.RED);
        }
    }
}
