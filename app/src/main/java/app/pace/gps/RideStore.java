package app.pace.gps;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.Set;

final class RideStore extends SQLiteOpenHelper {
    RideStore(Context c) {super(c,"rides.db",null,1);setWriteAheadLoggingEnabled(true);}
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE rides(_id INTEGER PRIMARY KEY AUTOINCREMENT,started INTEGER,total INTEGER,moving INTEGER,meters REAL,peak REAL,state INTEGER)");
        db.execSQL("CREATE INDEX ride_state ON rides(state,_id)");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int old,int ver) {}
    @Override public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        // A row still active after process recreation ends at the last saved sample.
        db.execSQL("UPDATE rides SET state=2 WHERE state=1");
    }
    private ContentValues values(Ride.Stats r,int state) {
        ContentValues v=new ContentValues();v.put("started",r.wall);v.put("total",r.total);v.put("moving",r.moving);
        v.put("meters",r.meters);v.put("peak",r.peak);v.put("state",state);return v;
    }
    void begin(Ride ride) {ride.id=getWritableDatabase().insertOrThrow("rides",null,values(ride.stats(ride.started),1));}
    void write(Ride.Stats r,int state) {
        if (getWritableDatabase().update("rides",values(r,state),"_id=?",new String[]{Long.toString(r.id)})!=1)
            throw new SQLiteException("Missing active ride");
    }
    Cursor history() {
        return getReadableDatabase().rawQuery("SELECT _id,started,total,moving,meters,peak,state FROM rides WHERE state<>1 ORDER BY _id DESC",null);
    }
    static Ride.Stats read(Cursor c) {
        return new Ride.Stats(c.getLong(0),c.getLong(1),c.getLong(2),c.getLong(3),c.getDouble(4),c.getDouble(5),c.getInt(6)==2);
    }
    void delete(Set<Long> ids,boolean all,long through) {
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
        try {
            if (all && ids.isEmpty()) db.delete("rides","state<>1 AND _id<=?",new String[]{Long.toString(through)});
            else if (all) {
                db.execSQL("CREATE TEMP TABLE IF NOT EXISTS keep_ids(id INTEGER PRIMARY KEY)");
                db.execSQL("DELETE FROM keep_ids");
                for(long id:ids) db.execSQL("INSERT INTO keep_ids VALUES(?)",new Object[]{id});
                db.delete("rides","state<>1 AND _id<=? AND _id NOT IN (SELECT id FROM keep_ids)",new String[]{Long.toString(through)});
                db.execSQL("DELETE FROM keep_ids");
            } else for(long id:ids) db.delete("rides","_id=? AND state<>1",new String[]{Long.toString(id)});
            db.setTransactionSuccessful();
        } finally {db.endTransaction();}
    }
}
