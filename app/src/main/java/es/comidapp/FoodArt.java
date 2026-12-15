package es.comidapp;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Small, locally drawn covers for recipes without a photograph. */
final class FoodArt extends View {
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int kind;
    private static final int LEAF=0xff286450, LIGHT=0xff88AC53, RED=0xffE55131,
            YELLOW=0xffffba33, WHITE=0xfffffcf0;

    private static final int[] BACKGROUNDS={0xffffebc6,0xffffded1,0xffe4efd7,0xffdceedf};
    public FoodArt(Context c){this(c,"");}
    FoodArt(Context c, String title) {
        super(c);
        String s=Recipe.normalize(title);
        if(s.matches(".*(tostada|tortilla|huevo|desayuno).*")) kind=0;
        else if(s.matches(".*(ensalada|tomate|gazpacho).*"))kind=1;
        else if(s.matches(".*(limo[n]|bizcocho|tarta).*"))kind=2;
        else kind=3;
    }
    private void oval(Canvas c,int color,float x,float y,float a,float b,float angle) {
        c.save(); c.rotate(angle,x,y); brush.setColor(color);
        c.drawOval(x-a,y-b,x+a,y+b,brush);
        c.restore();
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        c.scale(getWidth()/100f,getHeight()/100f);
        brush.setColor(BACKGROUNDS[kind]);
        c.drawRoundRect(0,0,100,100,16,16,brush);
        c.rotate(-12,50,50);
        if(kind==0) {
            oval(c,0xffeac48b,49,60,37,29,0);
            brush.setColor(0xffB15B2F);
            c.drawRoundRect(22,25,78,79,10,10,brush);
            oval(c,0xffB15B2F,50,34,32,17,0);
            brush.setColor(0xffEEAB57);
            c.drawRoundRect(26,28,74,75,8,8,brush);
            oval(c,0xffEEAB57,50,34,28,13,0);
            oval(c,WHITE,45,43,20,17,10); oval(c,WHITE,54,53,18,18,0);
            oval(c,YELLOW,50,48,12,12,0); oval(c,WHITE,46,44,3,2,-25);
        } else if(kind==1) {
            oval(c,0xffefb5a0,47,78,33,6,0);
            oval(c,RED,49,54,32,28,0);
            oval(c,0xffff8758,31,45,4,9,38);
            for(int i=0;i<5;i++){oval(c,LEAF,60,30,12,3,0);c.rotate(72,49,30);}
            oval(c,LEAF,51,23,2,9,20);
        } else if(kind==2) {
            oval(c,0xffccdab1,47,75,29,6,0);
            oval(c,YELLOW,49,53,34,23,-25);
            oval(c,0xffffd143,50,50,30,20,-25);
            oval(c,WHITE,36,45,8,2,-35);
            oval(c,LEAF,56,22,17,7,30); oval(c,LIGHT,78,23,12,5,-45);
        } else {
            oval(c,0xffbad4be,48,79,29,6,0);
            oval(c,LEAF,36,40,9,22,-40); oval(c,LIGHT,51,37,11,22,10);
            oval(c,LEAF,70,37,9,18,40); oval(c,RED,49,42,12,12,0);
            oval(c,YELLOW,65,46,10,10,0);
            brush.setColor(0xff2e7770); c.drawArc(15,9,85,79,0,180,true,brush);
            brush.setColor(WHITE); c.drawRoundRect(12,43,88,50,4,4,brush);
            for(int i=28;i<=72;i+=11)oval(c,WHITE,i,56,2,2,0);
        }
    }
}
