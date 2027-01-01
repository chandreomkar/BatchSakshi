package org.novyx.batchsakshi

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.AtomicFile
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

data class Bulletin(val id:String,val pages:Int,val count:Int,val posted:String,val hash:String) {
    val title get()=id.take(3).replaceFirstChar{it.uppercaseChar()}+" 2025 · "+when(id.substringAfter("_")){
        "central"->"Central NSQ";"state"->"State NSQ";else->"Spurious"
    }
}
data class Library(val rows:List<Notice>,val sources:List<Bulletin>,val folder:File,val portalRows:List<Notice>){
    val allRows=rows+portalRows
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
    // Only the nine-PDF archive can be restored from a ZIP. The extra snapshot is APK-owned.
    private val portal by lazy {
        val meta=catalog.getJSONObject("portal")
        val bytes=context.assets.open("portal.json").use{it.readBytes()}
        val actual=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
        check(actual==meta.getString("sha256"))
        val tables=JSONArray(bytes.toString(Charsets.UTF_8))
        check(tables.length()==meta.getInt("tables"))
        val notices=mutableListOf<Notice>()
        var count=0
        for(t in 0 until tables.length()){
            val table=tables.getJSONObject(t)
            val kind=table.getString("kind")
            val period=table.getString("month")
            val url=table.getString("url")
            val records=table.getJSONArray("rows")
            for(i in 0 until records.length()){
                val item=records.getJSONObject(i)
                count++
                val info=PortalInfo(period,if(kind=="nsq")"CDSCO NSQ" else "Spurious",
                    item.getString("agency"),item.getString("lab"),item.getString("manufactured"),
                    item.getString("remarks"),item.getString("reply"),item.getString("brand"),item.getString("makerName"))
                val expiry=item.getString("expiry")
                val month=Engine.month(expiry)
                val codes=item.getJSONArray("codes")
                for(j in 0 until codes.length()){
                    val code=codes.get(j) as String
                    notices.add(Notice("portal_${kind}_$period",item.getInt("row"),0,item.getString("product"),
                        item.getString("maker"),expiry,month,item.getString("raw"),item.getString("result"),url,
                        0f,0f,item.getBoolean("confirm") && month.isNotEmpty() && kind=="nsq",
                        code,Engine.key(code),info))
                }
            }
        }
        check(count==meta.getInt("rows") && notices.size==meta.getInt("links"))
        notices.toList()
    }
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
        return Library(list,docs,folder,portal)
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