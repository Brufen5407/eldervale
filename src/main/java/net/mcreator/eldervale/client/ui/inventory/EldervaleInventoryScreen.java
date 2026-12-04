package net.mcreator.eldervale.client.ui.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.mcreator.eldervale.client.party.PartyGfx;
import net.mcreator.eldervale.client.ui.kit.FantasyUi;
import net.mcreator.eldervale.client.ui.rpg.RpgMenuScreen;
import net.mcreator.eldervale.inventory.BackpackMenu;
import net.mcreator.eldervale.network.EldervaleModVariables;

/** Real container screen, server owns all items and unlocks. Search changes only the view. */
public final class EldervaleInventoryScreen extends EffectRenderingInventoryScreen<BackpackMenu> {
    private final Screen parent;
    private final List<Integer> visible = new ArrayList<>();
    private InventoryLayout layout;
    private EditBox search;
    private String query="";
    private int filter,page,selected=-1,lastCapacity=-1;
    private boolean viewInitialized;
    private static final String[] FILTERS={"All","Blocks","Durable","Other"};

    public EldervaleInventoryScreen(BackpackMenu menu,Inventory inv,Component title) {
        super(menu,inv,title);
        parent=EldervaleInventoryOpenEvents.takeReturnScreen();
    }
    @Override protected void init(){
        if(search!=null)query=search.getValue();
        layout=InventoryLayout.compute(width,height,menu.capacity());
        imageWidth=layout.width();imageHeight=layout.height();
        super.init();
        leftPos=layout.x();topPos=layout.y();
        search=new EditBox(font,layout.searchX()+16,layout.searchY()+3,layout.searchW()-20,11,Component.literal("Find item"));
        search.setBordered(false);
        search.setTextColor(FantasyUi.IVORY);
        search.setTextColorUneditable(FantasyUi.MUTED);
        search.setMaxLength(60);search.setValue(query);
        search.setHint(Component.literal("Search items..."));
        search.setResponder(value->{query=value;page=0;});
        addRenderableWidget(search);
        viewInitialized=false;
        lastCapacity=menu.capacity();
        refreshView();
    }

    private boolean filtered(){return filter!=0||!query.isBlank();}
    private int pages(){return Math.max(1,(visible.size()+layout.pageSize()-1)/layout.pageSize());}
    private void refreshView(){
        // Freeze the result positions while carrying or dragging a stack.
        if(!viewInitialized||menu.getCarried().isEmpty()){
            visible.clear();
            for(int i=BackpackMenu.STORAGE_START;i<menu.storageEnd();i++){
                if(!filtered()||matches(menu.getSlot(i).getItem()))visible.add(i);
            }
            viewInitialized=true;
        }
        page=Math.max(0,Math.min(page,pages()-1));
        for(int i=0;i<5;i++)place(i,layout.gearX()+6,layout.gearY()+i*layout.gearStep());
        for(int i=BackpackMenu.STORAGE_START;i<BackpackMenu.HOTBAR_START;i++)menu.setViewPosition(i,false,0,0);
        int start=page*layout.pageSize();
        for(int i=start;i<Math.min(start+layout.pageSize(),visible.size());i++){
            int index=visible.get(i),j=i-start;
            if(index<menu.storageEnd())place(index,layout.mainX()+j%9*18,layout.mainY()+j/9*18);
        }
        for(int i=0;i<9;i++)place(BackpackMenu.HOTBAR_START+i,layout.mainX()+i*18,layout.hotbarY());
    }
    private void place(int slot,int x,int y){menu.setViewPosition(slot,true,x-leftPos,y-topPos);}
    private boolean matches(ItemStack s){
        if(s.isEmpty())return false;
        String q=query.strip().toLowerCase(Locale.ROOT);
        if(!q.isEmpty()&&!s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)
                &&!BuiltInRegistries.ITEM.getKey(s.getItem()).toString().contains(q))return false;
        return switch(filter){
            case 1->s.getItem() instanceof BlockItem;
            case 2->s.isDamageableItem();
            case 3->!(s.getItem() instanceof BlockItem)&&!s.isDamageableItem();
            default->true;
        };
    }

    @Override public void onClose(){
        super.onClose();
        if(parent!=null&&minecraft!=null&&minecraft.player!=null&&minecraft.player.isAlive())minecraft.setScreen(parent);
    }
    @Override protected boolean hasClickedOutside(double mx,double my,int l,int t,int mb){return layout==null||!layout.containsWindow(mx,my);}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float pt){
        g.fillGradient(0,0,width,height,0x350A1028,0x550A0820);
        renderBg(g,pt,mx,my);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        if(layout!=null){
            // Tier data can arrive after the initial menu-open packet.
            if(lastCapacity!=menu.capacity()){
                clearWidgets();
                init();
            }
            refreshView();
        }
        super.render(g,mx,my,pt);
        renderTooltip(g,mx,my);
    }
    private boolean inside(double mx,double my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    private void changePage(int delta){page=Math.max(0,Math.min(pages()-1,page+delta));refreshView();}

    @Override public boolean mouseClicked(double mx,double my,int button){
        if(search!=null&&button==0){
            if(inside(mx,my,layout.searchX(),layout.searchY(),layout.searchW(),16)){
                if(menu.getCarried().isEmpty()){
                    search.mouseClicked(mx,my,button);
                    setFocused(search);search.setFocused(true);
                }
                return true;
            }
            search.setFocused(false);setFocused(null);
        }
        if(layout!=null&&button==0){
            if(inside(mx,my,layout.filterX(),layout.searchY(),layout.filterW(),16)){
                if(menu.getCarried().isEmpty()){
                    filter=(filter+1)%FILTERS.length;page=0;refreshView();
                }
                return true;
            }
            if(inside(mx,my,layout.mainX(),layout.navY(),17,14)){changePage(-1);return true;}
            if(inside(mx,my,layout.nextX(),layout.navY(),17,14)){changePage(1);return true;}
            if(inside(mx,my,layout.x()+4,layout.y()+3,35,14)){
                if(menu.getCarried().isEmpty()){
                    super.onClose();
                    minecraft.setScreen(parent!=null?parent:new RpgMenuScreen(null,null));
                }
                return true;
            }
            Slot slot=slotAt(mx,my);
            if(slot!=null)selected=slot.index;
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy){
        if(layout!=null&&layout.containsGrid(mx,my)&&sy!=0&&menu.getCarried().isEmpty()){
            changePage(sy>0?-1:1);return true;
        }
        return super.mouseScrolled(mx,my,sx,sy);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(search!=null&&search.isFocused()){
            if(key==256){search.setFocused(false);setFocused(null);return true;}
            search.keyPressed(key,scan,mods);
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public boolean charTyped(char c,int mods){
        if(search!=null&&search.isFocused())return search.charTyped(c,mods);
        return super.charTyped(c,mods);
    }
    @Override protected void renderBg(GuiGraphics g,float pt,int mx,int my){
        LocalPlayer player=minecraft!=null?minecraft.player:null;
        if(player==null||layout==null)return;
        var vars=player.getData(EldervaleModVariables.PLAYER_VARIABLES);
        int accent=PartyGfx.classColor(vars.PLAYER_CLASS);
        int used=0;for(int i=BackpackMenu.STORAGE_START;i<menu.storageEnd();i++)if(menu.getSlot(i).hasItem())used++;
        InventoryRenderer.drawWindow(g,font,layout,accent,used,menu.capacity(),FILTERS[filter],page,pages(),visible.size(),filtered(),search!=null&&search.isFocused());
        InventoryRenderer.drawModel(g,layout,mx,my,player);
        Slot hover=slotAt(mx,my);
        InventoryRenderer.drawSlots(g,layout,menu.slots,hover,menu.getCarried(),player.getInventory().selected);
        if(layout.hasDetails()){
            ItemStack shown=hover!=null&&hover.hasItem()?hover.getItem():!menu.getCarried().isEmpty()?menu.getCarried():selected>=0&&selected<menu.slots.size()&&menu.getSlot(selected).isActive()?menu.getSlot(selected).getItem():ItemStack.EMPTY;
            ItemDetailsPanel.render(g,font,minecraft,layout,accent,shown,!menu.getCarried().isEmpty()&&shown==menu.getCarried());
        }
    }
    private Slot slotAt(double mx,double my){
        for(Slot s:menu.slots)if(s.isActive()&&inside(mx,my,leftPos+s.x-1,topPos+s.y-1,18,18))return s;
        return null;
    }
}
