package com.masroofati.app;

import android.app.*;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.*;

public class MainActivity extends Activity {
    private static final int BG1=Color.rgb(20,35,91), BG2=Color.rgb(42,18,75);
    private static final int WHITE=Color.WHITE, MUTED=Color.rgb(207,211,238);
    private DB db;
    private String activeMonth;
    private LinearLayout page;
    private String historyMonth;
    private static final int REQUEST_BACKUP=701, REQUEST_RESTORE=702;
    private final String[][] groups = {
        {"صرفيات المتطلبات الشهرية","ic_family|المصرف الشهري لأفراد العائلة","ic_generator|مولد الكهرباء","ic_internet|تفعيل النت","ic_shopping|احتياجات المنزل والأفراد"},
        {"صرفيات المنزل","ic_grocery|فاتورة مسواك","ic_bread|صمون","ic_dairy|ألبان","ic_meat|لحوم","ic_vegetables|خضروات"},
        {"صرفيات شخصية","ic_personal|صرفيات شخصية","ic_car|صرفيات السيارة","ic_travel|المشاوير والسفرات"}
    };

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG1);
        getWindow().setNavigationBarColor(Color.rgb(20,15,48));
        db = new DB(this);
        activeMonth = getPreferences(0).getString("active_month", YearMonth.now().toString());
        db.ensureMonth(activeMonth);
        while (db.isArchived(activeMonth)) activeMonth = YearMonth.parse(activeMonth).plusMonths(1).toString();
        getPreferences(0).edit().putString("active_month", activeMonth).apply();
        db.ensureMonth(activeMonth);
        showHome();
    }

    private GradientDrawable shape(int c1, int c2, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{c1,c2});
        d.setCornerRadius(radius);
        d.setStroke(1,stroke);
        return d;
    }
    private TextView text(String s,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setPadding(8,7,8,7); return t;
    }
    private LinearLayout vertical() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER); return l; }
    private void addGap(LinearLayout l,int h){ View v=new View(this); l.addView(v,new LinearLayout.LayoutParams(1,h)); }
    private void base(String title) {
        ScrollView sc=new ScrollView(this);
        sc.setFillViewport(true);
        page=vertical(); page.setPadding(16,18,16,26);
        page.setBackgroundColor(Color.TRANSPARENT);
        sc.setBackgroundResource(R.drawable.app_background);
        sc.addView(page); setContentView(sc);
        TextView head=text(title,25,WHITE,true);
        page.addView(head); addGap(page,8);
    }
    private TextView button(String label,String icon,Runnable action) {
        TextView b=text(icon+"\n"+label,16,WHITE,true);
        b.setMinHeight(92); b.setBackground(shape(0x665F75D8,0x664A2C83,20,0x99B9B5FF));
        b.setElevation(4); b.setOnClickListener(v->action.run());
        return b;
    }
    private void section(String title) {
        TextView t=text(title,18,WHITE,true); t.setGravity(Gravity.RIGHT);
        t.setBackground(shape(0x554E5EB7,0x55452A80,15,0x668E9BFF));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.topMargin=12; p.bottomMargin=8;
        page.addView(t,p);
    }
    private LinearLayout mainTile(String title,String iconName,Runnable action) {
        LinearLayout tile=vertical(); tile.setGravity(Gravity.CENTER); tile.setPadding(4,4,4,5);
        int res=getResources().getIdentifier(iconName,"drawable",getPackageName());
        ImageView image=new ImageView(this);
        if(res!=0) image.setImageResource(res);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(100),dp(100));
        tile.addView(image,ip);
        TextView caption=text(title,11,WHITE,true); caption.setPadding(2,1,2,0);
        caption.setShadowLayer(3f,0f,1f,Color.BLACK);
        tile.setContentDescription(title);
        tile.setFocusable(true);
        android.util.TypedValue rippleValue = new android.util.TypedValue();
