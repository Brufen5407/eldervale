package net.mcreator.eldervale.client.ui.inventory;

/** Native GUI coordinates; the menu retains ordinary vanilla slot hit tests. */
public record InventoryLayout(int x,int y,int width,int height,int gearW,int gridW,int sideW) {
    public static InventoryLayout compute(int w,int h,int capacity) {
        int gear=w>=390?100:64,grid=170,side=w>=390?104:w>=310?72:0;
        int total=gear+grid+side+6+(side>0?3:0);
        if(total>w-4){gear=Math.max(42,w-4-grid-6);side=0;total=gear+grid+6;}
        int target=Math.max(169,97+((capacity+8)/9)*18);
        int height=Math.max(116,Math.min(target,h-8));
        return new InventoryLayout(Math.max(2,(w-total)/2),Math.max(2,(h-height)/2),total,height,gear,grid,side);
    }
    public int gearX(){return x+2;}
    public int gridX(){return x+gearW+5;}
    public int sideX(){return gridX()+gridW+3;}
    public int mainX(){return gridX()+5;}
    public int mainY(){return y+54;}
    public int navY(){return y+height-40;}
    public int hotbarY(){return y+height-20;}
    public int rows(){return Math.max(1,(navY()-mainY()-1)/18);}
    public int pageSize(){return rows()*9;}
    public int gearY(){return y+29;}
    public int gearStep(){return Math.min(20,Math.max(18,(height-51)/5));}
    public int searchX(){return gridX()+6;}
    public int searchY(){return y+24;}
    public int searchW(){return 101;}
    public int filterX(){return gridX()+112;}
    public int filterW(){return 52;}
    public int nextX(){return gridX()+gridW-23;}
    public boolean hasDetails(){return sideW>0;}
    public boolean containsWindow(double mx,double my){return mx>=x&&mx<x+width&&my>=y&&my<y+height;}
    public boolean containsGrid(double mx,double my){return mx>=gridX()&&mx<gridX()+gridW&&my>=mainY()-1&&my<navY();}
}
