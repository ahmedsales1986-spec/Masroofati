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
