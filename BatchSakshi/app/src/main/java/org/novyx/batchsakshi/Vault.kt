package org.novyx.batchsakshi

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

data class Bulletin(val id:String,val pages:Int,val count:Int,val posted:String,val hash:String) {
    val title get()=id.take(3).replaceFirstChar{it.uppercaseChar()}+" 2025 · "+when(id.substringAfter("_")){
        "central"->"Central NSQ";"state"->"State NSQ";else->"Spurious"
    }
}
data class Library(val rows:List<Notice>,val sources:List<Bulletin>,val folder:File){
    fun pdf(id:String)=File(folder,"$id.pdf")
}
class Vault(private val context:Context, private val dir:File=File(context.filesDir,"archive")){
    private val active=AtomicFile(File(dir,"active"))
    private val catalog=JSONObject(context.assets.open("catalog.json").bufferedReader().use{it.readText()})
    private val docs=catalog.getJSONArray("sources").let { a -> List(a.length()){ i->
        val d=a.getJSONObject(i)
        Bulletin(d.getString("id"),d.getInt("pages"),d.getInt("count"),d.getString("posted"),d.getString("sha256"))
    } }
    private val hashes=docs.associate{it.id+".pdf" to it.hash}+("ledger.sqlite" to catalog.getString("database"))
    private fun digest(f:File):String {
        val md=MessageDigest.getInstance("SHA-256")
        f.inputStream().buffered().use { input ->
            val buf=ByteArray(32768)
            while(true){val n=input.read(buf); if(n<0)break;md.update(buf,0,n)}
        }
        return md.digest().joinToString(""){"%02x".format(it)}
    }
    private fun current()=runCatching{String(active.readFully()).also{require(it in listOf("a","b"))}}.getOrNull()
    private fun inspect(folder:File):Library{
        require(hashes.all{(n,h)->digest(File(folder,n))==h})
        val list=mutableListOf<Notice>()
        SQLiteDatabase.openDatabase(File(folder,"ledger.sqlite").absolutePath,null,SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).use{ db->
            require(db.isDatabaseIntegrityOk)
            db.rawQuery("SELECT r.*,i.printed_id,i.search_key FROM rows AS r JOIN ids AS i USING(source,serial) ORDER BY r.source,r.serial,i.printed_id",null).use{c->
                while(c.moveToNext()){
                    list.add(Notice(c.getString(0),c.getInt(1),c.getInt(2),c.getString(3),c.getString(4),
                        c.getString(5),c.getString(6),c.getString(7),c.getString(8),c.getString(9),
                        c.getFloat(10),c.getFloat(11),c.getInt(12)==1,c.getString(13),c.getString(14)))
                }
            }
        }
        check(list.size==480 && list.count{it.code=="05240198"}==1 && list.count{it.code=="TST2301"}==5)
        return Library(list,docs,folder)
    }
    fun load():Library{
        val slot=current()
        if(slot!=null)runCatching{inspect(File(dir,slot))}.getOrNull()?.let{return it}
        return install()
    }
    fun verify()=inspect(File(dir,requireNotNull(current())))
    // Only the exact release pinned by this APK is trusted. ZIP entries never choose an output path.
    fun install(archive:InputStream?=null):Library{
        val slot=if(current()=="a")"b" else "a"
        val folder=File(dir,slot).apply{mkdirs()}
        if(archive==null){
            hashes.keys.forEach{n->context.assets.open("archive/$n").use{f->File(folder,n).outputStream().use{f.copyTo(it)}}}
        }else ZipInputStream(archive.buffered()).use{ stream->
            val seen=mutableSetOf<String>()
            while(true){
                val entry=stream.nextEntry?:break
                require(entry.name in hashes && seen.add(entry.name))
                File(folder,entry.name).outputStream().use{file->
                    val buf=ByteArray(32768);var size=0
                    while(true){val n=stream.read(buf);if(n<0)break
                        size+=n; require(size<8_000_000);file.write(buf,0,n)}
                }
            }
            require(seen==hashes.keys)
        }
        val library=inspect(folder)
        val out=active.startWrite()
        try{out.write(slot.toByteArray());active.finishWrite(out)}catch(e:Exception){active.failWrite(out);throw e}
        return library
    }
}