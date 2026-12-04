package net.mcreator.eldervale.client.ui.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.mcreator.eldervale.client.ui.kit.FantasyUi;
import net.mcreator.eldervale.client.ui.kit.UiKit;

public final class ItemDetailsPanel {
    private ItemDetailsPanel(){}
    public static void render(GuiGraphics g,Font f,Minecraft mc,InventoryLayout l,int accent,ItemStack s,boolean cursor){
        int x=l.sideX(),y=l.y()+21,w=l.sideW(),h=l.height()-24;
        FantasyUi.inset(g,x,y,w,h);
        FantasyUi.center(g,f,"Details",x+w/2,y+5,0.85F,FantasyUi.GOLD);
        UiKit.divider(g,x+4,x+w-4,y+16,FantasyUi.CYAN);
        if(s.isEmpty()){
            FantasyUi.center(g,f,"Hover an",x+w/2,y+39,0.8F,FantasyUi.MUTED);
            FantasyUi.center(g,f,"item",x+w/2,y+51,0.8F,FantasyUi.MUTED);return;
        }
        ItemInfo info=ItemInfo.of(mc,s);
        FantasyUi.slot(g,x+(w-22)/2,y+20,22,true);FantasyUi.item(g,f,s,x+(w-16)/2,y+23,16);
        int yy=y+47;
        for(var line:f.split(info.name(),w-8)){
            if(yy>y+68)break;g.drawString(f,line,x+4,yy,FantasyUi.IVORY,false);yy+=9;
        }
        g.drawString(f,"Qty: "+info.count(),x+4,yy,FantasyUi.MUTED,false);yy+=10;
        if(info.durabilityMax()>0&&yy+17<y+h){
            g.drawString(f,info.durabilityLeft()+"/"+info.durabilityMax(),x+4,yy,FantasyUi.IVORY,false);
            FantasyUi.bar(g,x+4,yy+11,w-8,4,info.durabilityLeft()/(double)info.durabilityMax(),FantasyUi.CYAN);yy+=19;
        }
        for(var c:info.extraLines())for(var row:f.split(c,w-8)){
            if(yy>y+h-10)return;
            g.drawString(f,row,x+4,yy,FantasyUi.MUTED,false);yy+=9;
        }
    }
}
