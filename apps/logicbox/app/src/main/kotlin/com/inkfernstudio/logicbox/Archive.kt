package com.inkfernstudio.logicbox

import android.content.Context
import android.database.sqlite.*
import kotlinx.serialization.json.Json
import com.inkfernstudio.logicbox.logic.*

class Archive(ctx:Context):SQLiteOpenHelper(ctx.applicationContext,"boards.db",null,1){
 private val codec=Json{ignoreUnknownKeys=true;encodeDefaults=true}
 override fun onCreate(db:SQLiteDatabase){
    db.execSQL("CREATE TABLE sessions(id TEXT PRIMARY KEY, data TEXT NOT NULL, kind TEXT, solved INTEGER, seconds INTEGER, errors INTEGER, stamp INTEGER)")
    db.execSQL("CREATE INDEX by_date ON sessions(solved,stamp)")
 }
 override fun onUpgrade(db:SQLiteDatabase,old:Int,next:Int){require(old==next)}
 fun save(id:String,s:Session){
    writableDatabase.execSQL("INSERT OR REPLACE INTO sessions VALUES(?,?,?,?,?,?,?)",arrayOf<Any>(id,codec.encodeToString(Session.serializer(),s),s.puzzle.kind.name,if(s.complete)1 else 0,s.seconds,s.misses,System.currentTimeMillis()))
 }
 fun load(id:String)=readableDatabase.rawQuery("SELECT data FROM sessions WHERE id=?",arrayOf(id)).use{
    if(it.moveToFirst())codec.decodeFromString(Session.serializer(),it.getString(0)) else null
 }
 fun solved(id:String)=readableDatabase.rawQuery("SELECT solved FROM sessions WHERE id=?",arrayOf(id)).use{it.moveToFirst() && it.getInt(0)==1}
 fun recent()=readableDatabase.rawQuery("SELECT id,kind,seconds FROM sessions WHERE solved=0 ORDER BY stamp DESC",null).use{
    buildList{while(it.moveToNext())add(Triple(it.getString(0),it.getString(1),it.getLong(2)))}
 }
}
