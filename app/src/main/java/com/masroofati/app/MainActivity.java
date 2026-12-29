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
import android.text.TextWatcher;
import android.text.Editable;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.*;

public class MainActivity extends Activity {
    private static final int BG1=Color.rgb(20,35,91), BG2=Color.rgb(42,18,75);
    private static final int WHITE=Color.WHITE, MUTED=Color.rgb(207,211,238);
    private static final String CURRENCY_LABEL="دينار عراقي";
    private DB db;
    private String activeMonth;
    private LinearLayout page;
    private boolean homeVisible=false;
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
        EdgeBackScrollView sc=new EdgeBackScrollView(this);
        sc.setFillViewport(true);
        page=vertical(); page.setPadding(16,18,16,26);
        page.setBackgroundColor(Color.TRANSPARENT);
        sc.setBackgroundResource(R.drawable.app_background);
        sc.addView(page); setContentView(sc);
        homeVisible=false;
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
        FrameLayout imageHolder=new FrameLayout(this);
        LinearLayout.LayoutParams holderParams=new LinearLayout.LayoutParams(dp(100),dp(100));
        holderParams.gravity=Gravity.CENTER_HORIZONTAL;
        ImageView image=new ImageView(this);
        if(res!=0) image.setImageResource(res);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        FrameLayout.LayoutParams imageParams=new FrameLayout.LayoutParams(dp(100),dp(100),Gravity.CENTER);
        imageHolder.addView(image,imageParams);
        tile.addView(imageHolder,holderParams);
        TextView caption=text(title,11,WHITE,true); caption.setPadding(2,1,2,0);
        caption.setShadowLayer(3f,0f,1f,Color.BLACK);
        tile.setContentDescription(title);
        tile.setFocusable(true);
        android.util.TypedValue rippleValue = new android.util.TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, rippleValue, true)) {
            tile.setForeground(getDrawable(rippleValue.resourceId));
        }
        tile.addView(caption,new LinearLayout.LayoutParams(-1,-2));
        tile.setMinimumHeight(dp(132));
        tile.setBackgroundColor(Color.TRANSPARENT);
        tile.setOnClickListener(v->action.run());
        return tile;
    }
    private int dp(int n){ return (int)(n*getResources().getDisplayMetrics().density+0.5f); }
    private void addIconGrid(LinearLayout target,String[] titles,String[] icons,Runnable[] actions,int columns) {
        for(int i=0;i<titles.length;i+=columns){
            LinearLayout r=row();
            for(int j=i;j<Math.min(i+columns,titles.length);j++){
                LinearLayout tile=mainTile(titles[j],icons[j],actions[j]);
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
                p.setMargins(dp(3),dp(3),dp(3),dp(3)); r.addView(tile,p);
            }
            for(int j=Math.min(i+columns,titles.length);j<i+columns;j++) r.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.setMargins(0,dp(3),0,dp(3)); target.addView(r,rp);
        }
    }
    private void showHome() {
        base("مصروفاتي");
        homeVisible=true;
        addIconGrid(page,
            new String[]{"تقارير الوارد والمصروف","المتطلبات الشهرية","صرفيات المنزل","صرفيات شخصية","الإيرادات","ترحيل الشهر","سجل الحركات","الأرشيف","النسخ الاحتياطي"},
            new String[]{"ic_report_new","ic_family","ic_grocery","ic_personal","ic_income","ic_month_transfer","ic_history_new","ic_archive_new","ic_backup_new"},
            new Runnable[]{this::showReports,()->showExpenseGroup(0),()->showExpenseGroup(1),()->showExpenseGroup(2),this::showIncomePage,this::confirmArchive,this::showHistory,this::showArchives,this::showBackupPage},3);
    }
    private void showReports(){
        base("تقارير الوارد والمصروف");
        page.addView(text("جميع المبالغ بالدينار العراقي",12,MUTED,true));
        String today=LocalDate.now().toString();
        String month=activeMonth;
        String year=month.substring(0,4);
        long dailyIncome=db.sum("income","date='"+today+"' AND period_month='"+month+"'");
        long dailyExpense=db.sum("expense","date='"+today+"' AND period_month='"+month+"'");
        long monthlyIncome=db.sum("income","period_month='"+month+"'");
        long monthlyExpense=db.sum("expense","period_month='"+month+"'");
        long monthlyNeeds=db.sum("expense","period_month='"+month+"' AND category IN ('المصرف الشهري لأفراد العائلة','مولد الكهرباء','تفعيل النت','احتياجات المنزل والأفراد')");
        long monthlyHome=db.sum("expense","period_month='"+month+"' AND category IN ('فاتورة مسواك','صمون','ألبان','لحوم','خضروات')");
        long monthlyPersonal=db.sum("expense","period_month='"+month+"' AND category IN ('صرفيات شخصية','صرفيات السيارة','المشاوير والسفرات')");
        long remaining=monthlyIncome-monthlyExpense;
        long annualIncome=db.sum("income","substr(period_month,1,4)='"+year+"'");
        long annualExpense=db.sum("expense","substr(period_month,1,4)='"+year+"'");

        section("ملخص الشهر الحالي • "+month);
        addReportMetricPair("إجمالي الوارد",monthlyIncome,"إجمالي المصروف",monthlyExpense);
        addReportHighlight(remaining>=0?"المتبقي من الوارد الشهري":"العجز الشهري",Math.abs(remaining));

        section("تفاصيل اليوم • "+today);
        addReportMetricPair("إجمالي الوارد اليومي",dailyIncome,"إجمالي المصروف اليومي",dailyExpense);

        section("توزيع المصروفات حسب الأقسام");
        addReportCategory("المتطلبات الشهرية",monthlyNeeds,monthlyExpense,0xFF8FB6FF);
        addReportCategory("صرفيات المنزل",monthlyHome,monthlyExpense,0xFFB39DFF);
        addReportCategory("الصرفيات الشخصية",monthlyPersonal,monthlyExpense,0xFF80CBC4);

        section("ملخص السنة الحالية • "+year);
        addReportMetricPair("إجمالي الوارد السنوي",annualIncome,"إجمالي المصروف السنوي",annualExpense);
        backButton();
    }
    private void addReportMetricPair(String label1,long value1,String label2,long value2){
        LinearLayout r=row();
        r.setGravity(Gravity.CENTER);
        r.addView(metric(label1,value1),new LinearLayout.LayoutParams(0,dp(104),1));
        r.addView(metric(label2,value2),new LinearLayout.LayoutParams(0,dp(104),1));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(108));
        p.setMargins(0,dp(2),0,dp(4));
        page.addView(r,p);
    }
    private void addReportCategory(String label,long value,long total,int color){
        LinearLayout card=vertical();
        card.setPadding(dp(12),dp(8),dp(12),dp(8));
        card.setBackground(shape(0x554E5EB7,0x55452A80,15,0x668E9BFF));
        LinearLayout heading=row();
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView name=text(label,13,WHITE,true);
        name.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        TextView amount=text(fmt(value)+" "+CURRENCY_LABEL,13,WHITE,true);
        amount.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
        heading.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        heading.addView(amount,new LinearLayout.LayoutParams(0,-2,1));
        card.addView(heading);
        int percent=total>0?(int)Math.min(100,Math.round((value*100.0)/total)):0;
        ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100); bar.setProgress(percent);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(color));
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0x55777799));
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(8));
        bp.topMargin=dp(5); card.addView(bar,bp);
        TextView share=text("نسبة القسم من إجمالي المصروف: "+percent+"%",11,MUTED,false);
        share.setGravity(Gravity.RIGHT);
        card.addView(share);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
        cp.setMargins(0,dp(3),0,dp(3)); page.addView(card,cp);
    }
    private void addReportHighlight(String label,long value){
        LinearLayout card=vertical();
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(10),dp(12),dp(10),dp(12));
        card.setBackground(shape(0x885C8A72,0x66432A7A,18,0xAA9BE0B0));
        card.addView(text(label,15,WHITE,true));
        card.addView(text(fmt(value)+" "+CURRENCY_LABEL,22,WHITE,true));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(104));
        p.setMargins(dp(4),dp(4),dp(4),dp(8));
        page.addView(card,p);
    }

    private void showExpenseGroup(int groupIndex){
        String[] g=groups[groupIndex];
        base(g[0]);
        String[] titles=new String[g.length-1], icons=new String[g.length-1]; Runnable[] actions=new Runnable[g.length-1];
        for(int i=1;i<g.length;i++){
            String[] item=g[i].split("\\|",2); int k=i-1;
            icons[k]=item[0]; titles[k]=item[1]; actions[k]=()->amountDialog(item[1],"expense");
        }
        addIconGrid(page,titles,icons,actions,3);
        backButton();
    }
    private void showIncomePage(){
        base("الإيرادات");
        addIconGrid(page,new String[]{"الإيراد الشهري","الإيراد اليومي"},new String[]{"ic_wallet","ic_income"},new Runnable[]{()->amountDialog("الإيراد الشهري","income"),()->amountDialog("الإيراد اليومي","income")},3);
        backButton();
    }
    private void showAccountsPage(){
        base("إدارة الحسابات");
        addIconGrid(page,new String[]{"سجل الحركات","سجل التعديلات والإلغاء","أرشيف الأشهر","ترحيل الشهر الحالي","نسخة احتياطية","استعادة نسخة"},
            new String[]{"ic_accounts","ic_wallet","ic_home","ic_month_transfer","ic_grocery","ic_shopping"},
            new Runnable[]{this::showHistory,this::showAudit,this::showArchives,this::confirmArchive,this::createBackup,this::restoreBackup},3);
        backButton();
    }
    private void showBackupPage(){
        base("النسخ الاحتياطي والاستعادة");
        addIconGrid(page,new String[]{"إنشاء نسخة احتياطية","استعادة نسخة احتياطية"},
            new String[]{"ic_backup_new","ic_archive_new"},
            new Runnable[]{this::createBackup,this::restoreBackup},2);
        page.addView(text("احتفظ بنسخة احتياطية في مكان آمن، وتأكد من اختيار الملف الصحيح قبل الاستعادة.",13,MUTED,false));
        backButton();
    }
    private View metric(String label,long value){
        LinearLayout c=vertical(); c.setGravity(Gravity.CENTER); c.setPadding(dp(5),dp(6),dp(5),dp(6));
        c.setBackground(shape(0x665C70C8,0x66432A7A,18,0x668DA4FF));
        TextView l=text(label,12,MUTED,true), v=text(fmt(value)+" "+CURRENCY_LABEL,15,WHITE,true);
        l.setMaxLines(2); l.setGravity(Gravity.CENTER); l.setIncludeFontPadding(true);
        v.setMaxLines(2); v.setGravity(Gravity.CENTER);
        c.addView(l,new LinearLayout.LayoutParams(-1,0,1));
        c.addView(v,new LinearLayout.LayoutParams(-1,0,1));
        return c;
    }
    private String fmt(long n){ return NumberFormat.getIntegerInstance(Locale.US).format(n); }
    private void addAmountFormatter(EditText input) {
    input.addTextChangedListener(new TextWatcher() {
        private boolean editing = false;

        @Override
        public void beforeTextChanged(
                CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(
                CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable editable) {
            if (editing) return;

            int oldCursor = input.getSelectionStart();
            if (oldCursor < 0) oldCursor = editable.length();

            String current = editable.toString();
            oldCursor = Math.min(oldCursor, current.length());

            int digitsBeforeCursor = 0;
            StringBuilder digits = new StringBuilder();

            for (int i = 0; i < current.length(); i++) {
                char ch = current.charAt(i);

                if (ch >= '0' && ch <= '9') {
                    digits.append(ch);
                    if (i < oldCursor) digitsBeforeCursor++;
                }
            }

            StringBuilder formatted = new StringBuilder();
            for (int i = 0; i < digits.length(); i++) {
                if (i > 0 && (digits.length() - i) % 3 == 0) {
                    formatted.append(',');
                }
                formatted.append(digits.charAt(i));
            }

            String result = formatted.toString();

            if (!result.equals(current)) {
                editing = true;
                input.setText(result);

                int newCursor = 0;
                int counted = 0;

                while (newCursor < result.length()
                        && counted < digitsBeforeCursor) {
                    if (result.charAt(newCursor) != ',') {
                        counted++;
                    }
                    newCursor++;
                }

                input.setSelection(newCursor);
                editing = false;
            }
        }
    });
}

    private void amountDialog(String category,String kind){
        EditText input=new EditText(this); input.setSingleLine(true); input.setInputType(2);
        input.setHint("المبلغ بالدينار العراقي");
        addAmountFormatter(input);
        new AlertDialog.Builder(this).setTitle(category).setMessage("أدخل المبلغ").setView(input)
            .setNegativeButton("إلغاء",null).setPositiveButton("حفظ",(d,w)->{
                String raw=normalizeDigits(input.getText().toString()).replace(",","").replace("٬","").trim();
                try{
                    long amount=Long.parseLong(raw);
                    if(amount<=0){ toast("يرجى إدخال مبلغ أكبر من صفر"); return; }
                    db.add(kind,category,amount,LocalDate.now().toString(),activeMonth);
                    toast("تم حفظ العملية بنجاح");
                }catch(Exception e){toast("يرجى إدخال مبلغ صحيح بدون كسور");}
            }).show();
    }
    private void confirmArchive(){
        if(db.isArchived(activeMonth)){
            toast("هذا الشهر مؤرشف بالفعل");
            return;
        }
        new AlertDialog.Builder(this).setTitle("ترحيل الشهر الحالي")
            .setMessage("سيتم حفظ حركات "+activeMonth+" في الأرشيف وفتح شهر جديد. هل تريد المتابعة؟")
            .setNegativeButton("إلغاء",null).setPositiveButton("ترحيل",(d,w)->{
                db.archive(activeMonth);
                activeMonth=YearMonth.parse(activeMonth).plusMonths(1).toString();
                getPreferences(0).edit().putString("active_month",activeMonth).apply();
                db.ensureMonth(activeMonth);
                toast("تمت أرشفة الشهر وفتح "+activeMonth);
                showHome();
            }).show();
    }
    private String normalizeDigits(String value){
        StringBuilder out=new StringBuilder();
        for(char ch:value.toCharArray()){
            if(ch>='٠' && ch<='٩') out.append((char)('0'+(ch-'٠')));
            else if(ch>='۰' && ch<='۹') out.append((char)('0'+(ch-'۰')));
            else out.append(ch);
        }
        return out.toString();
    }
    private void showHistory(){ showHistory(activeMonth); }
    private void showHistory(String month){
        historyMonth=month;
        base("سجل الحركات • "+month);
        Cursor c=db.getReadableDatabase().rawQuery("SELECT id,category,kind,amount,date,status FROM tx WHERE period_month=? ORDER BY id DESC",new String[]{month});
        if(c.getCount()==0) page.addView(text("لا توجد حركات مسجلة في هذا الشهر",16,MUTED,false));
        while(c.moveToNext()){
            long id=c.getLong(0); String category=c.getString(1), kind=c.getString(2).equals("income")?"إيراد":"صرف";
            long amount=c.getLong(3); String date=c.getString(4); boolean active=c.getInt(5)==1;
            TextView t=text(category+" • "+kind+(active?"":" • ملغاة")+"\n"+fmt(amount)+" "+CURRENCY_LABEL+"   |   "+date+(active?"\nاضغط لخيارات الحركة":"\nحركة ملغاة محفوظة بالسجل"),15,active?WHITE:MUTED,true);
            t.setGravity(Gravity.RIGHT); t.setBackground(shape(0x555F75D8,0x554A2C83,14,0x668E9BFF));
            if(active) t.setOnClickListener(v->transactionOptions(id,category,amount));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,4,0,4); page.addView(t,p);
        } c.close(); backButton();
    }
    private void transactionOptions(long id,String category,long oldAmount){
        new AlertDialog.Builder(this).setTitle(category).setItems(new String[]{"تعديل المبلغ","إلغاء الحركة مع حفظها في السجل"},(d,which)->{
            if(which==0) editTransaction(id,oldAmount);
            else new AlertDialog.Builder(this).setTitle("إلغاء الحركة").setMessage("ستبقى الحركة محفوظة في سجل التدقيق ولن تدخل في المجاميع. هل تريد المتابعة؟").setNegativeButton("رجوع",null).setPositiveButton("إلغاء الحركة",(x,y)->{db.reverse(id);showHistory(historyMonth);toast("تم إلغاء الحركة مع الاحتفاظ بسجلها");}).show();
        }).show();
    }
    private void editTransaction(long id,long oldAmount){
        EditText input=new EditText(this);
        input.setSingleLine(true);
        input.setInputType(2);
        input.setText(String.valueOf(oldAmount));
        addAmountFormatter(input);
        new AlertDialog.Builder(this).setTitle("تعديل المبلغ").setView(input).setNegativeButton("إلغاء",null).setPositiveButton("حفظ",(d,w)->{
            try{long n=Long.parseLong(normalizeDigits(input.getText().toString()).replace(",","").replace("٬","").trim()); if(n<=0){toast("يرجى إدخال مبلغ أكبر من صفر");return;} db.update(id,n); showHistory(historyMonth); toast("تم تعديل الحركة وحفظ سجل التعديل");}
            catch(Exception e){toast("المبلغ غير صحيح");}
        }).show();
    }
    private void showAudit(){
        base("سجل التعديلات والإلغاء");
        Cursor c=db.getReadableDatabase().rawQuery("SELECT tx_id,action,old_amount,new_amount,changed_at FROM audit ORDER BY id DESC",null);
        if(c.getCount()==0) page.addView(text("لا توجد تعديلات أو عمليات إلغاء",15,MUTED,false));
        while(c.moveToNext()){
            long txid=c.getLong(0); String action=c.getString(1); long old=c.getLong(2);
            String newValue=c.isNull(3)?"—":fmt(c.getLong(3))+" "+CURRENCY_LABEL;
            String label=action.equals("EDIT")?"تعديل حركة رقم ":"إلغاء حركة رقم ";
            TextView item=text(label+txid+"\nالسابق: "+fmt(old)+" "+CURRENCY_LABEL+"  •  الجديد: "+newValue+"\n"+c.getString(4),13,WHITE,true);
            item.setBackground(shape(0x555F75D8,0x554A2C83,14,0x668E9BFF));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,4,0,4); page.addView(item,lp);
        }
        c.close(); backButton();
    }
    private void showArchives(){
        base("أرشيف الأشهر");
        Cursor c=db.getReadableDatabase().rawQuery("SELECT month FROM months WHERE archived=1 ORDER BY month DESC",null);
        if(c.getCount()==0) page.addView(text("لا توجد أشهر مؤرشفة حتى الآن",16,MUTED,false));
        while(c.moveToNext()){
            String m=c.getString(0);
            TextView t=text("أرشيف شهر: "+m+"\nالإيرادات: "+fmt(db.sum("income","period_month='"+m+"'"))+" "+CURRENCY_LABEL+"     •     الصرفيات: "+fmt(db.sum("expense","period_month='"+m+"'"))+" "+CURRENCY_LABEL+"\nاضغط لعرض تفاصيل الشهر",14,WHITE,true);
            t.setBackground(shape(0x555F75D8,0x554A2C83,14,0x668E9BFF)); t.setOnClickListener(v->showHistory(m));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,5,0,5); page.addView(t,p);
        } c.close(); backButton();
    }
    private void createBackup(){
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("application/octet-stream");
        i.putExtra(Intent.EXTRA_TITLE,"Masroofati_Backup.db"); startActivityForResult(i,REQUEST_BACKUP);
    }
    private void restoreBackup(){
        new AlertDialog.Builder(this).setTitle("استعادة نسخة احتياطية").setMessage("سيتم استبدال بيانات التطبيق الحالية بالنسخة المختارة. تأكد من اختيار ملف النسخة الصحيح.")
            .setNegativeButton("إلغاء",null).setPositiveButton("اختيار ملف",(d,w)->{
                Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("*/*"); startActivityForResult(i,REQUEST_RESTORE);
            }).show();
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK || data==null || data.getData()==null) return;
        File candidate = new File(getCacheDir(), "restore_candidate.db");
        File current = getDatabasePath("masroofati.db");
        File previous = new File(getDatabasePath("masroofati.db").getParentFile(), "masroofati.db.previous");
        try{
            if(requestCode==REQUEST_BACKUP){
                db.getWritableDatabase().execSQL("PRAGMA wal_checkpoint(FULL)");
                db.close();
                try(InputStream in=new FileInputStream(current); OutputStream out=getContentResolver().openOutputStream(data.getData(), "w")){
                    if(out==null) throw new IOException("تعذر فتح ملف النسخة");
                    byte[] buf=new byte[8192]; int n;
                    while((n=in.read(buf))>0) out.write(buf,0,n);
                    out.flush();
                } finally { db=new DB(this); db.getWritableDatabase(); }
                toast("تم إنشاء النسخة الاحتياطية");
            }else if(requestCode==REQUEST_RESTORE){
                try(InputStream in=getContentResolver().openInputStream(data.getData()); OutputStream out=new FileOutputStream(candidate)){
                    if(in==null) throw new IOException("تعذر قراءة ملف النسخة");
                    byte[] buf=new byte[8192]; int n;
                    while((n=in.read(buf))>0) out.write(buf,0,n);
                    out.flush();
                }
                validateBackup(candidate);
                db.close();
                getDatabasePath("masroofati.db-wal").delete();
                getDatabasePath("masroofati.db-shm").delete();
                if(previous.exists() && !previous.delete()) throw new IOException("تعذر تجهيز النسخة السابقة");
                if(current.exists() && !current.renameTo(previous)) throw new IOException("تعذر حفظ قاعدة البيانات الحالية بأمان");
                if(!candidate.renameTo(current)){
                    if(previous.exists()) previous.renameTo(current);
                    throw new IOException("تعذر تثبيت النسخة الاحتياطية");
                }
                try{
                    db=new DB(this);
                    db.getWritableDatabase(); // يشغّل ترقية قاعدة البيانات عند الحاجة
                    activeMonth=getPreferences(0).getString("active_month",YearMonth.now().toString());
                    if(db.isArchived(activeMonth)) activeMonth=YearMonth.parse(activeMonth).plusMonths(1).toString();
                    getPreferences(0).edit().putString("active_month",activeMonth).apply();
                    db.ensureMonth(activeMonth);
                    if(previous.exists()) previous.delete();
                    showHome(); toast("تمت استعادة النسخة الاحتياطية والتحقق منها");
                }catch(Exception restoreError){
                    try{ db.close(); }catch(Exception ignored){}
                    current.delete();
                    if(previous.exists()) previous.renameTo(current);
                    db=new DB(this); db.getWritableDatabase();
                    throw restoreError;
                }
            }
        }catch(Exception e){
            candidate.delete();
            try{ if(db==null) db=new DB(this); db.getWritableDatabase(); }catch(Exception ignored){}
            toast("تعذرت العملية؛ تم الحفاظ على البيانات الحالية قدر الإمكان. تحقق من ملف النسخة ومساحة التخزين.");
        }
    }

    private void validateBackup(File file) throws IOException {
        if(!file.isFile() || file.length()<1024) throw new IOException("ملف النسخة فارغ أو غير مكتمل");
        SQLiteDatabase check=null;
        try{
            check=SQLiteDatabase.openDatabase(file.getAbsolutePath(),null,SQLiteDatabase.OPEN_READONLY);
            Cursor integrity=check.rawQuery("PRAGMA integrity_check",null);
            boolean healthy=integrity.moveToFirst() && "ok".equalsIgnoreCase(integrity.getString(0));
            integrity.close();
            if(!healthy) throw new IOException("قاعدة البيانات غير سليمة");
            requireColumns(check,"tx",new String[]{"id","kind","category","amount","date","period_month"});
            requireColumns(check,"months",new String[]{"month","archived"});
            int version=check.getVersion();
            if(version>=2){
                requireColumns(check,"tx",new String[]{"status"});
                requireColumns(check,"audit",new String[]{"id","tx_id","action","old_amount","new_amount","changed_at"});
            }
        }catch(IOException e){ throw e; }
        catch(Exception e){ throw new IOException("ملف النسخة ليس قاعدة بيانات مصروفاتي صالحة",e); }
        finally{ if(check!=null) check.close(); }
    }

    private void requireColumns(SQLiteDatabase database,String table,String[] required) throws IOException {
        Cursor c=database.rawQuery("PRAGMA table_info("+table+")",null);
        HashSet<String> found=new HashSet<>();
        while(c.moveToNext()) found.add(c.getString(1));
        c.close();
        for(String column:required) if(!found.contains(column)) throw new IOException("ملف النسخة يفتقد حقلاً أساسياً");
    }
    private class EdgeBackScrollView extends ScrollView {
        private float downX,downY;
        EdgeBackScrollView(Context context){ super(context); }
        @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){
            if(event.getAction()==android.view.MotionEvent.ACTION_DOWN){ downX=event.getX(); downY=event.getY(); }
            boolean handled=super.dispatchTouchEvent(event);
            if(event.getAction()==android.view.MotionEvent.ACTION_UP && !homeVisible){
                float dx=event.getX()-downX, dy=event.getY()-downY;
                float edge=dp(28), threshold=dp(85);
                if(Math.abs(dy)<dp(65) && Math.abs(dx)>threshold &&
                   ((downX<=edge && dx>0) || (downX>=getWidth()-edge && dx<0))){
                    showHome();
                }
            }
            return handled;
        }
    }

    @Override public void onBackPressed(){
        if(!homeVisible) showHome();
        else super.onBackPressed();
    }

    private void backButton(){ TextView b=text("العودة للرئيسية",13,WHITE,true); b.setPadding(12,12,12,12); b.setBackground(shape(0x554E5EB7,0x55452A80,14,0x668E9BFF)); b.setOnClickListener(v->showHome()); page.addView(b); }
    private void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }

    private class DB extends SQLiteOpenHelper{
        DB(Context c){super(c,"masroofati.db",null,2);}
        public void onCreate(SQLiteDatabase d){
            d.execSQL("CREATE TABLE tx(id INTEGER PRIMARY KEY AUTOINCREMENT,kind TEXT NOT NULL,category TEXT NOT NULL,amount INTEGER NOT NULL,date TEXT NOT NULL,period_month TEXT NOT NULL)");
            d.execSQL("CREATE TABLE months(month TEXT PRIMARY KEY,archived INTEGER NOT NULL DEFAULT 0)");
            d.execSQL("ALTER TABLE tx ADD COLUMN status INTEGER NOT NULL DEFAULT 1");
            d.execSQL("CREATE TABLE audit(id INTEGER PRIMARY KEY AUTOINCREMENT,tx_id INTEGER NOT NULL,action TEXT NOT NULL,old_amount INTEGER,new_amount INTEGER,changed_at TEXT NOT NULL)");
        }
        public void onUpgrade(SQLiteDatabase d,int oldVersion,int newVersion){
            if(oldVersion<2){
                d.execSQL("ALTER TABLE tx ADD COLUMN status INTEGER NOT NULL DEFAULT 1");
                d.execSQL("CREATE TABLE IF NOT EXISTS audit(id INTEGER PRIMARY KEY AUTOINCREMENT,tx_id INTEGER NOT NULL,action TEXT NOT NULL,old_amount INTEGER,new_amount INTEGER,changed_at TEXT NOT NULL)");
            }
        }
        void ensureMonth(String m){getWritableDatabase().execSQL("INSERT OR IGNORE INTO months(month,archived) VALUES(?,0)",new Object[]{m});}
        void add(String k,String cat,long a,String date,String month){
            SQLiteDatabase d=getWritableDatabase(); d.beginTransaction();
            try{ensureMonth(month); d.execSQL("INSERT INTO tx(kind,category,amount,date,period_month) VALUES(?,?,?,?,?)",new Object[]{k,cat,a,date,month}); d.setTransactionSuccessful();}
            finally{d.endTransaction();}
        }
        void archive(String m){ensureMonth(m);getWritableDatabase().execSQL("UPDATE months SET archived=1 WHERE month=?",new Object[]{m});}
        boolean isArchived(String m){
            Cursor c=getReadableDatabase().rawQuery("SELECT archived FROM months WHERE month=?",new String[]{m});
            boolean result=c.moveToFirst() && c.getInt(0)==1; c.close(); return result;
        }
        void update(long id,long amount){
            SQLiteDatabase d=getWritableDatabase(); d.beginTransaction();
            try{Cursor c=d.rawQuery("SELECT amount FROM tx WHERE id=? AND status=1",new String[]{String.valueOf(id)});
                if(c.moveToFirst()){long old=c.getLong(0); c.close(); d.execSQL("UPDATE tx SET amount=? WHERE id=? AND status=1",new Object[]{amount,id});
                    d.execSQL("INSERT INTO audit(tx_id,action,old_amount,new_amount,changed_at) VALUES(?,?,?,?,?)",new Object[]{id,"EDIT",old,amount,java.time.LocalDateTime.now().toString()});
                }else c.close(); d.setTransactionSuccessful();
            }finally{d.endTransaction();}
        }
        void reverse(long id){
            SQLiteDatabase d=getWritableDatabase(); d.beginTransaction();
            try{Cursor c=d.rawQuery("SELECT amount FROM tx WHERE id=? AND status=1",new String[]{String.valueOf(id)});
                if(c.moveToFirst()){long old=c.getLong(0); c.close(); d.execSQL("UPDATE tx SET status=0 WHERE id=?",new Object[]{id});
                    d.execSQL("INSERT INTO audit(tx_id,action,old_amount,new_amount,changed_at) VALUES(?,?,?,?,?)",new Object[]{id,"REVERSE",old,null,java.time.LocalDateTime.now().toString()});
                }else c.close(); d.setTransactionSuccessful();
            }finally{d.endTransaction();}
        }
        long sum(String kind,String where){
            Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM tx WHERE kind=? AND status=1 AND "+where,new String[]{kind});
            long n=0;if(c.moveToFirst())n=c.getLong(0);c.close();return n;
        }
    }
}
